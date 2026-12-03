package secs.SecsS14F1GetAttr

import de.znt.pac.DeoConstant
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsComposite
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.zsecs.SecsMessage

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to query the object attributes of a specific machine.<br/><br/>
It constructs an <b>yS14F1</b> with the following details:
<ul>
    <li><b>Container ID</b>: The container ID is set as the object ID and process job ID.</li>
</ul>
The constructed request is sent using the <b>S14F1</b> method. If the response indicates an error, an exception is thrown with the error code and error text from the response.
''')
class SecsS14F1GetAttr_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute(result="Result")
    public SecsMessage execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        def secsDataLvl1 = new SecsComposite()

        secsDataLvl1.add(new SecsAsciiItem(parameters.get(DeoConstant.PARAM_OBJSPEC) as String))
        secsDataLvl1.add(new SecsAsciiItem(parameters.get(DeoConstant.PARAM_OBJTYPE) as String))
        secsDataLvl1.add(new SecsComposite())
        secsDataLvl1.add(new SecsComposite())
        secsDataLvl1.add(new SecsComposite())

        def primary = new SecsMessage((byte) 14 ,  (byte) 1, true, secsDataLvl1)
        def response = secsGemService.requestMessage(primary)

        return response
    }
}