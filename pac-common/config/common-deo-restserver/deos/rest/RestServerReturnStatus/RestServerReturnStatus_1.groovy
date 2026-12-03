package rest.RestServerReturnStatus

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.restserver.RestRequest
import de.znt.services.restserver.RestResponse
import de.znt.services.secs.SecsGemService
import groovy.transform.CompileStatic
import groovy.transform.TypeCheckingMode
import groovy.xml.XmlSlurper
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.json.JSONObject

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@CompileStatic
@Deo(description='''
Returns API status information including SECS connection status,
current timestamp and API version.
''')
class RestServerReturnStatus_1 {

    private static final String API_VERSION = readVersionFromPom()

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SecsService")
    private SecsGemService secsService

    @DeoBinding(id = "Request")
    private RestRequest request

    @DeoBinding(id = "Response")
    private RestResponse response

    @DeoExecute
    public void execute() {
        try {
            JSONObject result = new JSONObject()

            // API Version
            result.put("apiVersion", API_VERSION)

            // Timestamp in ISO 8601 format
            String timestamp = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            result.put("timestamp", timestamp)

            // SECS Connection Status
            JSONObject secsStatus = new JSONObject()
            boolean isConnected = secsService.isConnected()
            secsStatus.put("connected", isConnected)
            secsStatus.put("status", isConnected ? "CONNECTED" : "DISCONNECTED")
            result.put("secsConnection", secsStatus)

            // Overall status
            result.put("status", isConnected ? "OK" : "DEGRADED")

            response.setBody(result.toString())

        } catch (Exception x) {
            logger.error("Failed to get API status: ${x.message}", x)
            JSONObject error = new JSONObject()
            error.put("status", "ERROR")
            error.put("message", x.message)
            response.setBody(error.toString())
        }
    }

    @CompileStatic(TypeCheckingMode.SKIP)
    private static String readVersionFromPom() {
        try {
            def pom = new XmlSlurper().parse(new File("pom.xml"))
            return pom.version.text()
        } catch (Exception ignored) {
            return "unknown"
        }
    }
}
