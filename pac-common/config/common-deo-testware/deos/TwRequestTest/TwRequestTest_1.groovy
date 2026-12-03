/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package TwRequestTest

import com.fasterxml.jackson.core.JsonProcessingException
import de.znt.pac.PacConfig
import de.znt.pac.TestwareConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.tw.TwService
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_TestWare
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO executes a series of Testware commands.<br/><br/>
The DEO performs the following steps:

<ul>
    <li>Retrieves the local host IP address and constructs the PAC instance IP and Jetty port.</li>
    <li>Logs the PAC instance IP and Jetty port.</li>
    <li>Constructs parameters and delegates the following Testware commands to the <b>TestWare</b> outbound trigger:
        <ul>
            <li>tw_binsum</li>
            <li>TwLogin</li>
            <li>TwLogout</li>
            <li>TwLotClose</li>
            <li>TwRunScript</li>
        </ul>
    </li>
    <li>Catches and throws a JSON processing exception if any errors occur during the execution.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_TestWare.TRIGGER_TW_BIN_SUM, category = TiOutbound.CATEGORY_TESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_TestWare.TRIGGER_TW_LOGIN, category = TiOutbound.CATEGORY_TESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_TestWare.TRIGGER_TW_LOGOUT, category = TiOutbound.CATEGORY_TESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_TestWare.TRIGGER_TW_LOT_CLOSE, category = TiOutbound.CATEGORY_TESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_TestWare.TRIGGER_TW_RUN_SCRIPT, category = TiOutbound.CATEGORY_TESTWARE, provider = TiOutbound.PROVIDER)
    ])
class TwRequestTest_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TwService")
    private TwService twService

    @DeoBinding(id = "TiOutbound_TestWare")
    private TiOutbound_TestWare tiOutbound

    @DeoExecute
    public void execute()
    {
        InetAddress localHost = InetAddress.getLocalHost();
        String ipAddress = localHost.getHostAddress();

        String pacInstanceIpAndJettyPort = ipAddress + ":" + TiConfig.getIntProperty("GUI.WebServer.SSLPort", 28001);
        logger.info pacInstanceIpAndJettyPort;

        try
        {
            Map<String, Object> parameters1 = new HashMap<>()
            def twDataBase = PacConfig.getStringProperty("TwDatabase", "")
            //parameters1.put(TestwareConstant.ARGUMENTS, "tw_binsum -d ${twDataBase} -l <lot> -p <program> -a <test area> -s COUNT")
            def result1 = tiOutbound.handleTwBinSum(parameters1)

            Map<String, Object> parameters2 = new HashMap<>()
            //parameters2.put(TestwareConstant.ARGUMENTS, "Test Argument")
            parameters2.put(TestwareConstant.SRVNAME, "Test Srvname")
            def result2 = tiOutbound.handleTwLogin(parameters2)

            Map<String, Object> parameters3 = new HashMap<>()
            //parameters3.put(TestwareConstant.ARGUMENTS, "Test Argument")
            parameters3.put(TestwareConstant.SRVNAME, "Test Srvname")
            def result3 = tiOutbound.handleTwLogout(parameters3)

            Map<String, Object> parameters4 = new HashMap<>()
            //parameters4.put(TestwareConstant.ARGUMENTS, "Test Argument")
            parameters4.put(TestwareConstant.SRVNAME, "Test Srvname")
            def result4 = tiOutbound.handleTwLotClose(parameters4)

            Map<String, Object> parameters5 = new HashMap<>()
            //parameters5.put(TestwareConstant.ARGUMENTS, "tw_binsum -d ${twDataBase} -l <lot> -p <program> -a <test area> -s COUNT")
            def result5 = tiOutbound.handleTwRunScript(parameters5)
        }
        catch (JsonProcessingException e)
        {
            throw new DeoExecutionException(e)
        }
    }
}