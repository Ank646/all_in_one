"""Offline fixtures: a tiny synthetic PAC repo + a generic repo, a temp config dir, and a scripted LLM."""
from __future__ import annotations

import json
import shutil
import textwrap
from pathlib import Path

import pytest
import yaml

from pac_agent.config import load_settings
from pac_agent.llm import ChatResult, ToolCall
from pac_agent.store import Store

ROOT = Path(__file__).resolve().parents[1]

DEO = '''\
package opcenter.MyNewCarrier

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = \'\'\'Registers a new carrier in Opcenter\'\'\')
class MyNewCarrier_1
{
    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CCamstarService")
    private Object camstarService

    @DeoBinding(id = "Parameters")
    private Map parameters

    @DeoExecute
    void execute()
    {
        logger.info("new carrier")
    }
}
'''

PROVIDER = '''\
package de.znt.ti.scenario

@DeoProvider(id = TiOutbound.PROVIDER, categories = [@DeoCategory(id = TiOutbound.CATEGORY)])
class TiOutbound
{
    public static final String PROVIDER = "TI-Outbound"
    public static final String CATEGORY = "Opcenter"
    public static final String BINDING_PARAMETERS = "Parameters"

    @DeoTrigger(id = "NewCarrier", category = CATEGORY, description = "new carrier",
                input = [@DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap)])
    void handleNewCarrier(Map p)
    {
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY, "NewCarrier", [(BINDING_PARAMETERS): p])
    }
}
'''

WIRING = '''\
<?xml version="1.0" encoding="UTF-8"?>
<deoWiringConfig>
  <deoWirings>
    <deoWiring id="TI-Outbound/Opcenter/NewCarrier" triggerProviderId="TI-Outbound"
               triggerCategoryId="Opcenter" triggerId="NewCarrier">
      <deoReferenceSequence>
        <deoReference deoId="MyNewCarrier" deoCategory="opcenter" deoUuid="u-1" execute="true" stopOnError="true">
          <inputBindingParameterDefinition id="Logger" bindingParameterId="Logger" bindingParameterSource="DEO"/>
          <inputBindingParameterDefinition id="CCamstarService" bindingParameterId="OpcenterMesService:Service" bindingParameterSource="GLOBAL"/>
          <inputBindingParameterDefinition id="Parameters" bindingParameterId="Parameters" bindingParameterSource="TRIGGER"/>
        </deoReference>
      </deoReferenceSequence>
    </deoWiring>
  </deoWirings>
  <deoDefinitions>
    <deoDefinition id="MyNewCarrier" category="opcenter" uuid="u-1"
                   path="deos/opcenter/MyNewCarrier/MyNewCarrier_1.groovy" version="1"/>
  </deoDefinitions>
</deoWiringConfig>
'''


PAC_XML = '''\
<?xml version="1.0" encoding="UTF-8"?>
<machineManager xmlns="http://www.znt-richter.com/pac_1_0">
  <multiLangId id="MachineManager"/>
  <machineTree machineTreeName="SECS"><machineTreeNode machineTreeNodeName="SECS">
    <machine machineName="SecsMachine">
      <multiLangId id="SECS"/>
      <parameterSetList>
        <parameterSet controlAlgorithm="">
          <multiLangId id="SV"/>
          <definitionList>
            <parameterDefinition type="String">
              <multiLangId id="InputBarCode">
                <translation language="SECS_DATATYPE">"A"</translation>
                <translation language="SECSVID">"3304"</translation>
                <translation language="SECSTYPE">"StatusVariable"</translation>
              </multiLangId>
            </parameterDefinition>
          </definitionList>
        </parameterSet>
      </parameterSetList>
      <deviceCommunication>
        <EQMachineReportList>
          <EQMachineReport reportId="21">
            <multiLangId id="BarCodeReport"/>
            <reportValueList><reportValue>SV@InputBarCode</reportValue></reportValueList>
          </EQMachineReport>
        </EQMachineReportList>
        <EQMachineEventList>
          <EQMachineEvent eventId="9520" enabled="true">
            <multiLangId id="AUTO-ALIGN-FIND-FAIL-SET"/>
            <linkedReportList>BarCodeReport</linkedReportList>
          </EQMachineEvent>
        </EQMachineEventList>
        <EQMachineAlarmList>
          <EQMachineAlarm alarmId="6778" enabled="false"><multiLangId id="ACC_ALIGNMENT_ERROR"/></EQMachineAlarm>
        </EQMachineAlarmList>
      </deviceCommunication>
    </machine>
  </machineTreeNode></machineTree>
</machineManager>
'''

JAVA_PAGE = '''\
package de.znt.ti.gui;

@DeoProvider(id = "GUI", categories = {@DeoCategory(id = "TiOperatorMainPage")})
public class TiOperatorMainPage {
    public static final String DEO_TRIGGER_DELETE_CLICKED = "DeleteClicked";
    public static final String DEO_TRIGGER_DELETE_CLICKED_FOR_PORT = DEO_TRIGGER_DELETE_CLICKED + "_PortList";

    @DeoTrigger(id = DEO_TRIGGER_DELETE_CLICKED_FOR_PORT, description = "delete on port list")
    public void onDelete() { }
}
'''


def write(root: Path, rel: str, text: str) -> None:
    p = root / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(text)


@pytest.fixture
def env(tmp_path, monkeypatch):
    pac = tmp_path / "pac-proj"
    write(pac, "config/common-deo-opcenter/deos/opcenter/MyNewCarrier/MyNewCarrier_1.groovy", DEO)
    write(pac, "config/common-deo-opcenter/common/de/znt/ti/scenario/TiOutbound.groovy", PROVIDER)
    write(pac, "config/common-deo-opcenter/config/DeoWiringConfig_1.xml", WIRING)
    write(pac, "config/xml/pac.xml", PAC_XML)
    write(pac, "src/main/java/de/znt/ti/gui/TiOperatorMainPage.java", JAVA_PAGE)
    gen = tmp_path / "py-tool"
    write(gen, "README.md", "# py-tool\nA small helper that computes carrier checksums.\n")
    write(gen, "src/Checksum.java", "package x;\npublic class CarrierChecksum {\n  public int compute(String s) { return s.hashCode(); }\n}\n")

    cdir = tmp_path / "config"
    shutil.copytree(ROOT / "config" / "profiles", cdir / "profiles")
    shutil.copy(ROOT / "config" / "models.yaml", cdir / "models.yaml")
    (cdir / "repos.yaml").write_text(yaml.safe_dump({"repos": [
        {"name": "proj", "path": str(pac), "kind": "code", "profile": "auto", "description": "PAC project"},
        {"name": "tool", "path": str(gen), "kind": "code", "description": "helper tool", "depends_on": ["proj"]},
    ]}))
    monkeypatch.setenv("PAC_AGENT_DATA", str(tmp_path / "data"))
    s = load_settings(cdir)
    st = Store(s.data_dir / "index.db")
    from pac_agent.ingest.runner import ingest
    ingest(s, st, None, embed=False, progress=lambda *_: None)
    return s, st


class FakeLLM:
    """Scripted LLM: `script[role]` is a list of ChatResult (or dict for chat_json) consumed in order.
    Roles with no script are reported unavailable, like an unreachable server."""

    def __init__(self, script: dict):
        self.script = {k: list(v) for k, v in script.items()}
        self.calls = 0
        self.seen: list[tuple[str, list]] = []

    def available(self, role):
        return role in self.script

    def role_enabled(self, role):
        return role in self.script

    def chat(self, role, messages, tools=None, **kw):
        self.calls += 1
        self.seen.append((role, messages))
        return self.script[role].pop(0)

    def chat_json(self, role, messages, **kw):
        self.calls += 1
        self.seen.append((role, messages))
        return self.script[role].pop(0)


def call(name, **args):
    return ChatResult("", [ToolCall(f"c-{name}", name, args)])


def say(text):
    return ChatResult(text, [])
