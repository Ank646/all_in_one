package secs.SecsPerformPPSelect

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
PP-SELECT for local recipe
''')
class SecsPerformPPSelect_1 {

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding(id = "SelectProcessProgramCmd")
    private String selectProcessProgramCmd = "PP_SELECT"

    @DeoExecute(input = ["TiContainer"])
    public void execute(TiContainer container)
    {
        def currentRecipe = container.getRecipe()
        def selectProcessProgramMap = new HashMap<String, Object>()
        def selectRecipeMap = new HashMap<String, Object>()

        selectRecipeMap.put(DeoConstant.PARAM_PPID, currentRecipe)
        selectProcessProgramMap.put(DeoConstant.PARAM_CMD, selectProcessProgramCmd)
        selectProcessProgramMap.put(DeoConstant.PARAM_CMD_PARAMETERS, selectRecipeMap)
        tiOutboundEQUIPMENT.handleS2F41SelectProcessProgram(equipment.getId(), selectProcessProgramMap)
    }
}
