
package de.znt.camstar.custom.service;

/*
 * Copyright (c) 2020, by znt Zentren fuer Neue Technologien GmbH. 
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

import de.znt.camstar.custom.service.dto.LotReworkRequestDto;

public class LotReworkRequest
extends LotReworkRequestDto<LotReworkResponse>
{
    public LotReworkRequest(Boolean cancelWIPTracking, String container, String reworkReason, String toStepType, String toWorkflowStep)
    {
        new LotReworkRequest(cancelWIPTracking, container, reworkReason, toStepType, toWorkflowStep, false, false, false);
    }

    public LotReworkRequest(Boolean cancelWIPTracking, String container, String reworkReason, String toStepType, String toWorkflowStep, Boolean splitBins, Boolean triggerMoveIn, Boolean yieldOffRejects)
    {
        getInputData().setCancelWIPTracking(cancelWIPTracking ? "True" : "False");
        getInputData().setContainer(container);
        getInputData().setReworkReason(reworkReason);
        getInputData().setToStepType(toStepType);
        getInputData().setToWorkflowStep(toWorkflowStep);
        getInputData().setSplitBins(splitBins ? "True" : "False");
        getInputData().setTriggerMoveIn(triggerMoveIn ? "True" : "False");
        getInputData().setYieldOffRejects(yieldOffRejects ? "True" : "False");
    }
}
