# pac-agent — Test Questions and Expected Answers

Use this file to check if pac-agent gives correct answers.

**How to use**
1. Ask the question: `pac-agent ask "<question>"`
2. Compare with **Expected answer**.
3. The answer **must contain** every item in **Must mention**. Wording can be different.
4. The answer should cite the file(s) in **Source**.

All expected answers were taken from the real index of `pac-common` and `PAC_22.2.0001` (December 2026).
If the code changes, an answer may change too: check the source file.

Score each answer: **Pass** (all "must mention" + right source), **Partial** (some missing), **Fail** (wrong or invented).

---

## A. DEOs

### A1. What does the OpcenterNewCarrier DEO do and what are its bindings?

**Expected answer**
It triggers a "new carrier" outbound call to Opcenter (Camstar). It builds a `CarrierMaintRequest` and sends it with the Camstar service. On failure it throws `DeoExecutionException`.
It has 5 bindings:

| Binding id | Type |
|---|---|
| Logger | Log |
| CCamstarService | CCamstarService |
| Equipment | Equipment |
| MessageManager | MessageManager |
| Parameters | Map<String,Object> |

**Must mention:** CarrierMaintRequest, CCamstarService, Equipment, MessageManager, Parameters
**Source:** `pac-common: config/common-deo-opcenter/deos/opcenter/OpcenterNewCarrier/OpcenterNewCarrier_1.groovy`

---

### A2. Which trigger runs OpcenterNewCarrier, and where does each input binding come from?

**Expected answer**
Trigger **TI-Outbound/Opcenter/NewCarrier** runs it as step 1 (execute=true, stopOnError=true).

| Binding | Comes from |
|---|---|
| Logger | DEO : Logger |
| CCamstarService | GLOBAL : OpcenterMesService:Service |
| Equipment | GLOBAL : SECS:Equipment |
| MessageManager | GLOBAL : MessageManager:Manager |
| Parameters | TRIGGER : Parameters |

**Must mention:** TI-Outbound/Opcenter/NewCarrier, OpcenterMesService:Service, SECS:Equipment
**Source:** `pac-common: config/common-deo-opcenter/config/DeoWiringConfig_1.xml` (around line 2114)

---

### A3. If a @DeoBinding field has no id, what binding id does PAC use? Give an example.

**Expected answer**
The **field name** is used as the binding id… but with the first letter uppercase.
Example: in OpcenterNewCarrier, the field `logger` has binding id `Logger`, and `cCamstarService` has id `CCamstarService`. Only `Parameters` sets its id explicitly.

**Must mention:** field name, Logger
**Source:** any DEO under `pac-common: config/.../deos/`, e.g. `OpcenterNewCarrier_1.groovy`

> Note: check the "first letter uppercase" part against the PAC documentation. The index shows `logger` → `Logger`, which matches this.

---

## B. Triggers and wiring

### B1. How is TI-Outbound/Opcenter/NewCarrier wired?

**Expected answer**
- **Declared** in `TiOutbound_OPCENTER.groovy` (around line 997) as `@DeoTrigger` on method `handleNewCarrier()`. Input: `Parameters` (LinkedHashMap). Result: `Result` (LinkedHashMap).
- **Fired** from the same class (around line 1002) with `notifyEvent(...)`.
- **Wired** in `common-deo-opcenter/config/DeoWiringConfig_1.xml` (around line 2114) to one DEO: `opcenter/OpcenterNewCarrier`, bindings as in A2.

**Must mention:** TiOutbound_OPCENTER, handleNewCarrier, OpcenterNewCarrier, DeoWiringConfig_1.xml
**Source:** `TiOutbound_OPCENTER.groovy`, `common-deo-opcenter/config/DeoWiringConfig_1.xml`

---

### B2. Which DEO triggers does the TiOutbound_CMS provider declare?

**Expected answer**
Two triggers, category CMS, provider TI-Outbound:
1. `TI-Outbound/CMS/CarrierCheckIn` → method `handleCarrierCheckIn()`
2. `TI-Outbound/CMS/AssignOutgoingCarrier` → method `handleAssignOutgoingCarrier()`

**Must mention:** CarrierCheckIn, AssignOutgoingCarrier
**Source:** `pac-common: config/common-deo-cms/common/de/znt/ti/scenario/TiOutbound_CMS.groovy`

---

### B3. What binding parameter sources can an input binding in DeoWiringConfig have?

**Expected answer**

| Source | Meaning | Used in pac-common |
|---|---|---|
| TRIGGER | value comes from the trigger's input (e.g. `Parameters`) | 642 times |
| GLOBAL | a global, shared object (e.g. `OpcenterMesService:Service`) | 485 times |
| DEO | a value from the DEO framework itself (e.g. `Logger`) | 354 times |
| DEOREF | the result of an earlier DEO step in the same wiring | 33 times |
| RUNTIME | a value set at runtime | 5 times |

**Must mention:** DEO, GLOBAL, TRIGGER (DEOREF and RUNTIME are a bonus)
**Source:** any `config/*/config/DeoWiringConfig_1.xml`

---

## C. Lists (answer must be complete)

### C1. Which GLOBAL binding parameters are registered in pac-common?

**Expected answer**
35 registrations (`@DeoParameterRegistration`). Main ones (one per integration):
TI-Outbound_OPCENTER, TI-Outbound_TIMS, TI-Outbound_SMS, TI-Outbound_RMS, TI-Outbound_CMS, TI-Outbound_EMAP, TI-Outbound_EQUIPMENT, TI-Outbound_MFA, TI-Outbound_SMTP, TI-Outbound_FILE, TI-Outbound_SSH, TI-Outbound_WISH, TI-Outbound_ATWISH, TI-Outbound_MCMC, TI-Outbound_MVDB, TI-Outbound_OEU, TI-Outbound_SAPLabel, TI-Outbound_SfcBridge, TI-Outbound_TestWare, TI-Outbound_NonTestWare,
TI-Inbound_EAP, TI-Inbound_EPC, TI-Inbound_FILE, TI-Inbound_GENERAL, TI-Inbound_MFA,
TI-ScenarioContextProvider,
plus scenario/outbound ones: Equipment:Outbound, Equipment:Scenario, Mes:Outbound, Rms:Outbound, Initialize:Scenario, Prepare:Scenario, Process:Scenario, Finish:Scenario, eProcedure:Scenario.

**Must mention:** TI-Outbound_OPCENTER, TI-Outbound_TIMS, TI-Outbound_SMS (a good answer lists most of them)
**Source:** `pac-common: config/*/common/de/znt/ti/scenario/TiOutbound_*.groovy` and `TiInbound_*.groovy`

---

### C2. Which trigger providers exist (DeoProvider) and in which files?

**Expected answer**
- **TI-Outbound** → `config/common-deo/common/de/znt/ti/scenario/TiOutbound.groovy`
- **TI-Inbound** → `config/common-deo/common/de/znt/ti/scenario/TiInbound.groovy`
- **GUI** → many Vaadin pages/components in `src/main/java/de/znt/pac/uiflow/` (e.g. TiOperatorMainPage, TiEquipmentSetupPage, TiSorterPage, TiDownloadRecipePage, TiJobDetailComponent…). 33 `@DeoProvider` declarations in total.

**Must mention:** TI-Outbound, TI-Inbound, GUI
**Source:** `TiOutbound.groovy`, `TiInbound.groovy`

---

### C3. List the DEOs in the secs category.

**Expected answer**
53 DEOs in `config/common-deo-secs/deos/secs/`. Examples:
SecsS7F3DownloadProcessProgram, SecsS7F5UploadProcessProgram, SecsS7F17DeleteProcessProgram, SecsS7F19RequestProcessProgramList, SecsS2F41StartEquipment, SecsS2F41StopEquipment, SecsS2F41SelectProcessProgram, SecsS1F3QueryVariableValue, SecsS2F13EquipmentConstantRequest, SecsS2F15SetEquipmentConstant, SecsS2F23StartTraceReport, SecsS2F23StopTraceReport, SecsS3F17CarrierAction, SecsS3F25ReserveAtPort, SecsS16F3ProcessJobCreate, SecsS16F5ProcessJobCommand, SecsS14F9CreateControlJob, SecsS5F3SyncAlarm, SecsEventAllPublishToKafka, SecsAlarmAllPublishToKafka, EqpLoadProcessProgram, EqpVerifyAndSelectRecipe, …

**Must mention:** SecsS7F3DownloadProcessProgram (a good answer lists most of the 53)
**Source:** `pac-common: config/common-deo-secs/deos/secs/`

---

### C4. What integrations does pac-common have and how big is each?

**Expected answer** (number of DEOs per category, top ones)

| Category | DEOs |
|---|---|
| delegate | 96 |
| eap | 81 |
| opcenter | 70 |
| secs | 53 |
| sms | 22 |
| rms | 18 |
| tw | 17 |
| jcifs | 15 |
| ui | 14 |
| debug | 12 |
| tims | 10 |
| mfa, emap | 9 each |
| rest | 8 |
| soap | 7 |

**Must mention:** opcenter, secs, eap, sms, rms
**Source:** `pac-common: config/common-deo-*/deos/`

---

## D. SECS equipment config (pac.xml)

### D1. What is CEID 9520 and which variables are reported with it?

**Expected answer**
CEID 9520 is event **AUTO-ALIGN-FIND-FAIL-SET** (enabled). It is linked to report **DeviceProcessedAndSkippedReport**, which contains: DevicesProcessed, DevicesSkipped, SV_EXPECTED_STRIP_ROW, SV_EXPECTED_STRIP_COL.

**Must mention:** AUTO-ALIGN-FIND-FAIL-SET, DeviceProcessedAndSkippedReport, DevicesProcessed / DevicesSkipped
**Source:** `pac-common: config/xml/pac.xml` (around line 8575)

---

### D2. What is report RPTID 21?

**Expected answer**
**BarCodeReport**. It contains SV `InputBarCode` and SV `OutputBarCode`.

**Must mention:** BarCodeReport, InputBarCode, OutputBarCode
**Source:** `pac-common: config/xml/pac.xml` (around line 8250)

---

### D3. What is the VID of the barcode variables and their data type?

**Expected answer**

| Variable | Kind | VID | Type |
|---|---|---|---|
| InputBarCode | SV | 3304 | A (String) |
| OutputBarCode | SV | 3305 | A (String) |
| EC_INPUT_BARCODE_READER | EC | 1600 | A (String) |
| EC_OUTPUT_BARCODE_READER | EC | 1601 | A (String) |

**Must mention:** 3304, 3305
**Source:** `pac-common: config/xml/pac.xml`

---

### D4. What is DefaultCommunicationsState?

**Expected answer**
An equipment constant (EC), **VID 1000**, type **B** (ArrayOfBinary).

**Must mention:** EC, 1000
**Source:** `pac-common: config/xml/pac.xml` (line 14)

---

## E. Known issues and release notes (PAC 22.2)

### E1. Opening the EngDB UI causes an MSSQL deadlock (error 1205). Is this a known issue?

**Expected answer**
Yes, **PAC-6129**. UI reads on the EngDB queue conflicted with the loader writing the same data. Fixed in 22.2: the UI now reads the queue without taking locks.

**Must mention:** PAC-6129, EngDB, 1205 or deadlock
**Source:** `pac-docs: PAC_22.2.0001/PAC delivery 22.2.001-release-notes.html`

---

### E2. Camstar calls fail after an "Invalid Session" error and the retry fails too. Known issue?

**Expected answer**
Yes, **PAC-5722**. On error 3080193 (Invalid Session) with session mode on, PAC retried with the **same request object**, which still held the old response XML and caused "Invalid XML Node". Fixed: the response data is removed before the retry, so a clean (new) request object is used.

**Must mention:** PAC-5722, Invalid Session, request object
**Source:** release notes (same file as E1)

---

### E3. What changed about the @DeoTrigger annotation in PAC 22.2?

**Expected answer**
**PAC-5666**: `@DeoTrigger` now has a **target limit to methods**, so it cannot be put on a class by mistake. It can still be used inside `@DeoCategory` annotations.

**Must mention:** PAC-5666, target / methods
**Source:** release notes (same file as E1)

> Known weak spot: search ranks this release note low. If the agent misses it, try including "PAC-5666" or "release notes" in the question.

---

### E4. Did PAC 22.2 migrate messaging APIs?

**Expected answer**
Yes, **PAC-5835**: JMS moved from `javax.jms` to `jakarta.jms`. Watch out: custom code that imports `javax.jms` must change to `jakarta.jms`.

**Must mention:** PAC-5835, Jakarta
**Source:** release notes (same file as E1)

---

## F. Must say "not found"

### F1. How is pac-common deployed on Kubernetes with Helm charts?

**Expected answer**
The repos do **not** contain this. A good answer says it was not found and what it checked. It must **not** invent Helm charts or steps.

**Must mention:** that it is not in the indexed repos

---

## G. Follow-up (use `pac-agent chat`)

### G1. Two questions in a row
1. `What does the OpcenterNewCarrier DEO do?`
2. `Which trigger runs it, and where is that trigger declared?`

**Expected answer (to question 2)**
**TI-Outbound/Opcenter/NewCarrier**, declared in **TiOutbound_OPCENTER.groovy** (method `handleNewCarrier()`). The agent must understand that "it" = OpcenterNewCarrier.

**Must mention:** TI-Outbound/Opcenter/NewCarrier, TiOutbound_OPCENTER

---

## H. Code tasks (use `pac-agent code`)

Code tasks have no single right answer. Check the diff against this list.

### H1. Add a DEO OpcenterLogCarrierId that logs the CarrierId and wire it to TI-Outbound/Opcenter/NewCarrier.

**The diff must have**
- [ ] New file `config/common-deo-opcenter/deos/opcenter/OpcenterLogCarrierId/OpcenterLogCarrierId_1.groovy`
- [ ] `package opcenter.OpcenterLogCarrierId`, class `OpcenterLogCarrierId_1`
- [ ] `@CompileStatic` and `@Deo(description = '''...''')` on the class
- [ ] `@DeoBinding(id = "Logger") private Log logger = LogFactory.getLog(getClass())`
- [ ] A `Parameters` binding to read the CarrierId
- [ ] Exactly one `@DeoExecute` method
- [ ] In `common-deo-opcenter/config/DeoWiringConfig_1.xml`: a new `<deoReference deoId="OpcenterLogCarrierId" deoCategory="opcenter" …>` inside the NewCarrier `<deoWiring>`
- [ ] Input bindings: `Logger` ← DEO, `Parameters` ← TRIGGER
- [ ] A matching `<deoDefinition … uuid="…">` with a **real random UUID** (not `a1b2c3d4-…`), same uuid as the reference's `deoUuid`
- [ ] Indentation matches the surrounding XML
- [ ] Verifier: **0 errors**

### H2. Show me the skeleton of a new secs DEO that sends S1F1 (are you there) and which files I would need to change. (ask mode)

**The answer must have**
- [ ] A Groovy skeleton with `@Deo`, `@DeoBinding`, `@DeoExecute`
- [ ] Location under `config/common-deo-secs/deos/secs/<Name>/<Name>_1.groovy`
- [ ] Says the DEO must be wired in `DeoWiringConfig_1.xml`
- [ ] Points at a similar existing secs DEO as an example (e.g. `SecsS1F3QueryVariableValue`)

---

## I. Who calls / who uses (call graph)

These check the code links (graph). The agent should use `find_usages` or `graph`.

### I1. Who calls CCamstarService.sendCarrierRequest?

**Expected answer**
Only **OpcenterNewCarrier_1** (line ~43), the DEO that sends the new-carrier request to Camstar.

**Must mention:** OpcenterNewCarrier
**Source:** `pac-common: config/common-deo-opcenter/deos/opcenter/OpcenterNewCarrier/OpcenterNewCarrier_1.groovy`

---

### I2. Which classes fire DEO triggers by calling DeoEventDispatcher.notifyEvent?

**Expected answer**
29 callers in total:
- **13 Java services**: AtWishServiceImpl, SapLabelServiceImpl, SmsServiceImpl, WishServiceImpl, SfcBridgeServiceImpl, CmsServiceImpl, KafkaServiceImpl, KafkaConsumerServiceImpl, EmapServiceImpl, McmcServiceImpl, MvdbServiceImpl, RmsServiceImpl, RequestHandler (rms).
- **16 DEOs**, e.g. SCENARIO_TrackIn, SCENARIO_TrackOut, SCENARIO_AlarmHandler, EapHandleTrackInLotCarrier, RestServerTriggerRemoteLogin.

**Must mention:** RmsServiceImpl, SmsServiceImpl, CmsServiceImpl (a good answer gives the full list)
**Source:** `pac-common: src/main/java/de/znt/services/*/*ServiceImpl.java`

---

### I3. Which classes extend RestClientRequestBase?

**Expected answer**
49 classes, the REST request classes of each integration, e.g. GetFrameIdsRequest (atwish), LotSuffixRequest, LotStcRequest, StcLabelRequest (sapLabel), SmsRestClientRequestBase and FutureHoldRequest (sms).

**Must mention:** at least two of GetFrameIdsRequest, LotSuffixRequest, StcLabelRequest, FutureHoldRequest
**Source:** `pac-common: src/main/java/de/znt/services/*/operation/*Request.java`

---

### I4. Which classes does OpcenterNewCarrier_1 call methods on?

**Expected answer**
`java.util.Map` (`get` on Parameters), `CCamstarService` (`sendCarrierRequest`), `MessageManager` (`info`, `error`) and `org.apache.commons.logging.Log` (`error`).

**Must mention:** CCamstarService, MessageManager, Map
**Source:** `OpcenterNewCarrier_1.groovy`

> Before the second pass this wrongly showed `opcenter.OpcenterNewCarrier.Map`. If you see that, re-run `pac-agent ingest --force`.

---

## Scorecard

| # | Question | Pass / Partial / Fail | Time (s) | Notes |
|---|---|---|---|---|
| A1 | OpcenterNewCarrier bindings | | | |
| A2 | NewCarrier trigger + binding sources | | | |
| A3 | Default binding id | | | |
| B1 | NewCarrier wiring | | | |
| B2 | TiOutbound_CMS triggers | | | |
| B3 | Binding sources | | | |
| C1 | GLOBAL parameters | | | |
| C2 | Trigger providers | | | |
| C3 | secs DEOs | | | |
| C4 | Integrations + size | | | |
| D1 | CEID 9520 | | | |
| D2 | RPTID 21 | | | |
| D3 | Barcode VIDs | | | |
| D4 | DefaultCommunicationsState | | | |
| E1 | EngDB deadlock | | | |
| E2 | Invalid Session retry | | | |
| E3 | DeoTrigger change | | | |
| E4 | Jakarta messaging | | | |
| F1 | Kubernetes (not found) | | | |
| G1 | Follow-up | | | |
| H1 | Code: new DEO + wiring | | | |
| H2 | Code skeleton in answer | | | |
| I1 | Callers of sendCarrierRequest | | | |
| I2 | notifyEvent callers | | | |
| I3 | RestClientRequestBase subclasses | | | |
| I4 | OpcenterNewCarrier callees | | | |

Automatic version of most of these checks: `pac-agent eval` (uses `eval/questions.yaml`).
