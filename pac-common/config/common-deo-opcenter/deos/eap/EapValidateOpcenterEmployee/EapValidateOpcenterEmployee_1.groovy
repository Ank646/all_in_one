package eap.EapValidateOpcenterEmployee

import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.resources.i18n.PacAllI18n
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.ti.scenario.TiOutbound_OPCENTER
import de.znt.discretemfg.domainobject.resource.Equipment

@CompileStatic
@Deo(description='''
Validate OpCenter employee.<br/>
<b></b>
''')
class EapValidateOpcenterEmployee_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutboundOPCENTER

    @DeoBinding
    Equipment equipment

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoExecute
    public void execute()
    {
        try {
            tiOutboundOPCENTER.handleQueryEmployee(equipment)
        }
        catch (DeoExecutionException ex)
        {
            def errorMessage = PacAllI18n.localize(EapValidateOpcenterEmployee_1.class, "TiOperatorMainPage.OperatorId.NotFound.Error")
            messageManager.error(errorMessage)
            throw new DeoExecutionException(errorMessage)
        }
    }
}