package eap.EapCleanCJPJ

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsComposite
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.ti.scenario.TiOutbound_EQUIPMENT


@CompileStatic
@Deo(description='''
Delete the Control and Process job of equipment.<br/>
<b></b>
''')
class EapCleanCJPJ_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding
    TiContainer container

    @DeoBinding
    Equipment equipment

    //@DeoBinding
    //TiProcessJob tiProcessJob

    @DeoExecute
    public void execute()
    {
        def parametersGetAttr = new HashMap()
        parametersGetAttr.put(DeoConstant.PARAM_OBJSPEC,"")
        parametersGetAttr.put(DeoConstant.PARAM_OBJTYPE,"ProcessJob")

        def secsMsgS14F2 = tiOutboundEQUIPMENT.handleS14F1GetAttr(equipment.getId(),parametersGetAttr)
        def getResponseValueList = secsMsgS14F2.getData().getValueList()

        def root = getResponseValueList.get(0) as SecsComposite
        def objId = findObjID(root)
        def containerId = container.getId()

        ArrayList jobDequeueList = []
        for (obj in objId)
        {
            if(((String) obj).indexOf(containerId) >= 0)
            {
                jobDequeueList.add(obj as String)
            }
        }

        def parametersGetAttr2 = new HashMap()
        parametersGetAttr2.put(DeoConstant.PARAM_OBJSPEC,"")
        parametersGetAttr2.put(DeoConstant.PARAM_OBJTYPE,"ControlJob")

        def secsCJMsgS14F2 = tiOutboundEQUIPMENT.handleS14F1GetAttr(equipment.getId(),parametersGetAttr2)
        def getResponseCJValueList = secsCJMsgS14F2.getData().getValueList()

        def rootCJ = getResponseCJValueList.get(0) as SecsComposite
        def objIdCJ = findObjID(rootCJ)
        ArrayList cjList = []
        for (obj in objIdCJ)
        {
            if(((String) obj).indexOf(containerId) >= 0)
            {
                cjList.add(obj as String)
            }
        }

        if (jobDequeueList.size() > 0)
        {
            tiOutboundEQUIPMENT.handleS16F17ProcessJobDequeue(equipment.getId(),jobDequeueList)
        }

        if (cjList.size() > 0)
        {
            for (cj in cjList)
            {
                def parameters = new HashMap()
                parameters.put(DeoConstant.PARAM_JOB_ID, cj)
                parameters.put(DeoConstant.PARAM_CMD, (short) 4)
                parameters.put(DeoConstant.PARAM_PARAMETER_NAME, "ACTION")
                parameters.put(DeoConstant.PARAM_PARAMETER_VALUE,(short) 1)

                tiOutboundEQUIPMENT.handleS16F27ControlJobCommand(equipment.getId(), parameters)
            }
        }
    }

    protected List findObjID (SecsComposite root)
    {
        def objId = []

        for (int i = 0; i < root.getSize(); i++)
        {
            def item = root.getChild(i).getValueList().get(1) as SecsComposite
            for (int x = 0; x < item.getSize(); x++)
            {
                if (item instanceof SecsComposite)
                {
                    def item2 = item.getChild(x).getValueList().get(0) as SecsAsciiItem
                    if (item2.getString() == "ObjID")
                    {
                        def item3 = item.getChild(x).getValueList().get(1) as SecsAsciiItem
                        objId.add(item3.getString())
                    }
                }
            }
        }
        return objId
    }
}