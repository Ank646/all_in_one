package opcenter.OpcenterOnlineQuery


import de.znt.camstar.semisuite.service.dto.OnlineQueryRequest
import de.znt.camstar.semisuite.service.dto.OnlineQueryResponseDto
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterOnlineQuery_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Map parameters

    @DeoExecute(result="Map")
    public Map execute()
    {
        def queryName = parameters.get("QueryName")
        def request = new OnlineQueryRequest(queryName as String)

        def params = parameters.get("Parameters") as HashMap<String, Object>
        params.entrySet().forEach {it -> {
            def key = it.getKey()
            def value = it.getValue()

            def paramItem = request.getInputData().getParameters().addParametersItem()
            paramItem.setName(key)
            paramItem.setDefaultValue(value as String)
        }}

        def response = cCamstarService.onlineQuery(request)
        def results = new HashMap()

        def recordSetHeader = response.getRecordSetHeader()
        recordSetHeader.getRecordSetColumns().forEachRemaining {it -> {
            String key = it.getName()

            def count = 1
            def rows = response.getRecordSet().getRecordSetRows()
            while (rows.hasNext())
            {
                OnlineQueryResponseDto.OnlineQueryRow row = rows.next() as OnlineQueryResponseDto.OnlineQueryRow
                def childParameter = row.getChildParameter(key)

                def record = new HashMap<String, String>()
                record.put(key, childParameter.getValue())
                results.put(count, record)
                count++
            }
        }}

        return results
    }
}