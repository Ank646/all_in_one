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

package opcenter.OpcenterWIPMainMoveNonStandard

import de.znt.camstar.semisuite.service.dto.TiMoveNonStdRequest
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to perform a non-standard move operation for a given container.<br/><br/>
It constructs a <b>TiMoveNonStdRequest</b> and sends the request to Opcenter. 
''')
class OpcenterWIPMainMoveNonStandard_1
{

    public static final String CANCEL_WIPTRACKING = "CancelWIPTracking"
    public static final String SPLIT_BINS         = "SplitBins"
    public static final String TRIGGER_MOVE_IN    = "TriggerMoveIn"
    public static final String YIELD_OFF_REJECTS  = "YieldOffRejects"
    public static final String TO_STEP_TYPE       = "ToStepType"
    public static final String TRUE               = "True"
    public static final String FALSE              = "False"
    public static final String PREVIOUSSTEPS      = "PREVIOUSSTEPS"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def prevStep = container.getPreviousStep()
        //        def prevWorkflow = containerWrapper.getPreviousWorkflow()

        def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERWIPMAINMOVENONSTANDAR_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
        def cancelWIPTracking = container.getPropertyContainer().getString("CancelWIPTracking", "True")

        def request = new TiMoveNonStdRequest()
        request.getInputData().setContainer(container.getId())
        request.getInputData().getToWorkflowStep().setName(prevStep);
        request.getInputData().initChildParameter(CANCEL_WIPTRACKING, cancelWIPTracking, false)
        request.getInputData().initChildParameter(SPLIT_BINS, FALSE, false)
        request.getInputData().initChildParameter(TRIGGER_MOVE_IN, FALSE, false)
        request.getInputData().initChildParameter(YIELD_OFF_REJECTS, FALSE, false)
        request.getInputData().initChildParameter(TO_STEP_TYPE, PREVIOUSSTEPS, false)
        request.getInputData().setEmployee(operatorId)

        camstarService.moveNonStandard(request)
    }
}