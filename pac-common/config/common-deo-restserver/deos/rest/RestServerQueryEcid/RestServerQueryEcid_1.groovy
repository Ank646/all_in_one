package rest.RestServerQueryEcid

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.util.TiUtils
import de.znt.services.restserver.RestRequest
import de.znt.services.restserver.RestResponse
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S2F13EquipmentConstantRequest
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.zsecs.composite.SecsComposite
import de.znt.zsecs.composite.SecsDataItem
import de.znt.zsecs.sml.SecsItemType
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import groovy.transform.TypeCheckingMode
import de.znt.pac.deo.annotations.*
import org.json.JSONArray
import org.json.JSONObject

@CompileStatic
@Deo(description='''
Query Equipment Constants from REST request via EcidList.<br/>
EcidList may contain numeric ECIDs or string variable names (detected from first element).
''')
class RestServerQueryEcid_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SecsService")
    private SecsGemService secsService

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "Request")
    private RestRequest request

    @DeoBinding(id = "Response")
    private RestResponse response

    @DeoExecute
    public void execute()
    {
        def reqInJson = new JSONObject(request.getBody())

        if (!secsService.isConnected()) {
            logger.error("SECS connection is not established")
            response.setBody(errorResponse("SECS connection failed") as String)
            return
        }

        def ecidJsonArray = reqInJson.getJSONArray("EcidList")
        if (ecidJsonArray.length() == 0) {
            response.setBody(errorResponse("EcidList is empty") as String)
            return
        }

        if (ecidJsonArray.get(0) instanceof String) {
            // Query by variable names
            def variableNameList = new ArrayList<String>()
            for (int i = 0; i < ecidJsonArray.length(); i++) {
                variableNameList.add(ecidJsonArray.getString(i))
            }

            try {
                def parameters = new HashMap<String, Object>()
                parameters.put("VariableNameList", variableNameList)
                def result = tiOutbound.handleS2F13EquipmentConstantRequest(equipment.getId(), parameters)
                List valueList = result.get("ValueList") as List

                logger.info("Variable Name List = $variableNameList, Value List = $valueList")
                response.setBody(successResponseByName(variableNameList, valueList) as String)
            } catch (Exception x) {
                logger.error("Failed to query variable name: ${x.message}", x)
                response.setBody(errorResponse("Query variable name failed: ${x.message}") as String)
            }
        } else {
            // Query by numeric ECIDs
            def defaultVidDataType = TiConfig.getStringProperty("Esa.SECS.Secs.DataType.VID", "U4")
            def ecidList = new ArrayList<Long>()
            for (int i = 0; i < ecidJsonArray.length(); i++) {
                ecidList.add(ecidJsonArray.getLong(i))
            }

            try {
                def s2f13Request = new S2F13EquipmentConstantRequest()
                for (Long ecid : ecidList) {
                    def secsComponent = SecsDataItem.createDataItem(SecsDataItem.ItemName.VID, SecsItemType.valueOf(defaultVidDataType), ecid.intValue())
                    s2f13Request.addECID(secsComponent)
                }

                def s2f14Response = secsService.sendS2F13EquipmentConstantRequest(s2f13Request)

                def valueList = new ArrayList()
                for (int i = 0; i < s2f14Response.getData().getSize(); i++) {
                    def variableValue = s2f14Response.getData().getECV(i)
                    def value = extractValue(variableValue)
                    valueList.add(value)
                }

                logger.info("ECID List = $ecidList, Value List = $valueList")
                response.setBody(successResponse(ecidList, valueList) as String)
            } catch (Exception x) {
                logger.error("Failed to query ECID: ${x.message}", x)
                response.setBody(errorResponse("Query ECID failed: ${x.message}") as String)
            }
        }
    }

    private static JSONObject successResponseByName(List<String> nameList, List valueList) {
        JSONObject map = new JSONObject()
        map.put("Result", "Success")
        JSONObject values = new JSONObject()
        for (int i = 0; i < nameList.size(); i++) {
            values.put(nameList.get(i), valueList.get(i))
        }
        map.put("Values", values)
        return map
    }

    private static JSONObject successResponse(List<Long> ecidList, List valueList) {
        JSONObject map = new JSONObject()
        map.put("Result", "Success")
        JSONObject values = new JSONObject()
        for (int i = 0; i < ecidList.size(); i++) {
            values.put(ecidList.get(i).toString(), valueList.get(i))
        }
        map.put("Values", values)
        return map
    }

    private static JSONObject errorResponse(String message) {
        JSONObject map = new JSONObject()
        map.put("Result", "Error")
        map.put("Message", message)
        return map
    }

    @CompileStatic(TypeCheckingMode.SKIP)
    private static Object extractValue(def dataItem) {
        if (dataItem == null) {
            return null
        }

        // Check if it's a list type (L) - preserve nested structure
        if (dataItem instanceof SecsComposite) {
            SecsComposite listItem = (SecsComposite) dataItem
            JSONArray jsonArray = new JSONArray()
            int size = listItem.getSize()
            for (int i = 0; i < size; i++) {
                def childItem = listItem.getChild(i)
                jsonArray.put(extractValue(childItem))
            }
            return jsonArray
        }

        def typeName = dataItem.getClass().getSimpleName()

        // For numeric array types (F4, F8, I*, U*), check if multiple values
        if (typeName.startsWith("SecsF")) {
            int size = dataItem.getSize()
            if (size > 1) {
                JSONArray jsonArray = new JSONArray()
                for (int i = 0; i < size; i++) {
                    float f = dataItem.getFloat(i)
                    jsonArray.put(Float.valueOf(f))
                }
                return jsonArray
            }
            // Single float value
            float f = dataItem.getFloat(0)
            return Float.valueOf(f)
        } else if (typeName == "SecsU4Item" || typeName == "SecsU8Item" || typeName == "SecsI4Item" || typeName == "SecsI8Item") {
            // U4, U8, I4, I8 - use string conversion and parse as long
            String strValue = TiUtils.getStatusVariableValueAsString(dataItem)
            // Handle array format like "1 2 3" (space-separated values)
            if (strValue.contains(" ")) {
                JSONArray jsonArray = new JSONArray()
                for (String part : strValue.split(" ")) {
                    jsonArray.put(Long.parseLong(part.trim()))
                }
                return jsonArray
            }
            return Long.parseLong(strValue)
        } else if (typeName == "SecsU1Item" || typeName == "SecsU2Item" || typeName == "SecsI1Item" || typeName == "SecsI2Item") {
            // U1, U2, I1, I2 - use string conversion and parse as integer
            String strValue = TiUtils.getStatusVariableValueAsString(dataItem)
            // Handle array format like "1 2 3" (space-separated values)
            if (strValue.contains(" ")) {
                JSONArray jsonArray = new JSONArray()
                for (String part : strValue.split(" ")) {
                    jsonArray.put(Integer.parseInt(part.trim()))
                }
                return jsonArray
            }
            return Integer.parseInt(strValue)
        }

        // For other types (Ascii, Boolean, Binary, etc.), return as string
        return TiUtils.getStatusVariableValueAsString(dataItem)
    }
}