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

package opcenter.OpcenterWIPMainValidation

import de.znt.camstar.semisuite.service.dto.TiMoveInRequest
import de.znt.camstar.semisuite.service.dto.TiMoveOutRequest
import de.znt.camstar.semisuite.service.dto.TiTrackInRequest
import de.znt.camstar.semisuite.service.dto.TiTrackOutRequest
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterWIPMainValidation_1
{

    public static final String NORMAL = "NORMAL"

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CamstarService camstarService

    @DeoBinding
    TiProcessJob processJob

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def containers = processJob.getContainers()
        if (containers.size() > 1)
        {
            def mainContainer = containers.get(0)
            def wipFlag = mainContainer.getWIPFlag()
            def containerNameList = TiUtils.getContainerNameList(processJob)

            if (wipFlag.equals("MoveIn"))
            {
                def request = new TiMoveInRequest(containerNameList, NORMAL)
                request.removeExecute()
                def response = camstarService.moveIn(request)
                if (!response.isSuccessful())
                {
                    String errorDescription = response.getExceptionData().getErrorDescription()
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }
            else if (wipFlag.equals("TrackIn"))
            {
                def request = new TiTrackInRequest(equipment.getSystemId(), NORMAL, containerNameList)
                if (mainContainer.isItemProcessing())
                {
                    containers.each {container ->
                        {
                            def items = container.getItems()
                            for (def item in items)
                            {
                                if (new TiItemWrapper(item).isTrackInSelection())
                                {
                                    def wafer = request.getInputData().getWafersDetails().addWafersDetailsItem()
                                    wafer.setContainer(container.getId())
                                    wafer.setWaferScribeNumber(item.getScribeId())
                                }
                            }
                        }
                    }
                }
                //            else
                //            {
                //                if (mainContainer.isRequiredTrackInQty())
                //                {
                //                    def qty = mainContainer.getTrackInQty()
                //                    request.getInputData().setTrackInQty(qty + "")
                //                }
                //            }
                request.removeExecute()
                def response = camstarService.trackIn(request)
                if (!response.isSuccessful())
                {
                    String errorDescription = response.getExceptionData().getErrorDescription()
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }
            else if (wipFlag.equals("TrackOut"))
            {
                def request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, containerNameList)
                if (mainContainer.isItemProcessing())
                {
                    containers.each {container ->
                        {
                            def items = container.getItems()
                            for (def item in items)
                            {
                                if (new TiItemWrapper(item).isTrackInSelection())
                                {
                                    def wafer = request.getInputData().getWafersDetails().addWafersDetailsItem()
                                    wafer.setContainer(container.getId())
                                    wafer.setWaferScribeNumber(item.getScribeId())
                                }
                            }
                        }
                    }
                }
                //            else
                //            {
                //                if (mainContainer.isRequiredTrackInQty())
                //                {
                //                    def qty = mainContainer.getTrackInQty()
                //                    request.getInputData().setTrackInQty(qty + "")
                //                }
                //            }
                request.removeExecute()
                def response = camstarService.trackOut(request)
                if (!response.isSuccessful())
                {
                    String errorDescription = response.getExceptionData().getErrorDescription()
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }
            else if (wipFlag.equals("MoveOut"))
            {
                def request = new TiMoveOutRequest(NORMAL, containerNameList)
                request.removeExecute()
                def response = camstarService.moveOut(request)
                if (!response.isSuccessful())
                {
                    String errorDescription = response.getExceptionData().getErrorDescription()
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }
        }
        else
        {
            def container = containers.get(0)
            def wipFlag = container.getWIPFlag()

            if (wipFlag.equals("MoveIn"))
            {
                def request = new TiMoveInRequest(container.getId(), NORMAL)
                request.removeExecute()
                def response = camstarService.moveIn(request)
                if (!response.isSuccessful())
                {
                    String errorDescription = response.getExceptionData().getErrorDescription()
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }
            else if (wipFlag.equals("TrackIn"))
            {
                def request = new TiTrackInRequest(equipment.getSystemId(), NORMAL, container.getId())
                if (container.isItemProcessing())
                {
                    def items = container.getItems()
                    for (def item in items)
                    {
                        if (new TiItemWrapper(item).isTrackInSelection())
                        {
                            def wafer = request.getInputData().getWafersDetails().addWafersDetailsItem()
                            wafer.setWaferScribeNumber(item.getScribeId())
                        }
                    }
                }
                else
                {
                    if (container.isRequiredTrackInQty())
                    {
                        def qty = container.getTrackInQty()
                        request.getInputData().setTrackInQty(qty + "")
                    }
                }
                request.removeExecute()
                def response = camstarService.trackIn(request)
                if (!response.isSuccessful())
                {
                    String errorDescription = response.getExceptionData().getErrorDescription()
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }
            else if (wipFlag.equals("TrackOut"))
            {
                def request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, container.getId())
                if (container.isItemProcessing())
                {
                    def items = container.getItems()
                    for (def item in items)
                    {
                        if (new TiItemWrapper(item).isTrackInSelection())
                        {
                            def wafer = request.getInputData().getWafersDetails().addWafersDetailsItem()
                            wafer.setWaferScribeNumber(item.getScribeId())
                        }
                    }
                }
                else
                {
                    if (container.isRequiredTrackInQty())
                    {
                        def qty = container.getQty()
                        request.getInputData().setTrackOutQty(qty + "")
                    }
                }
                request.removeExecute()
                def response = camstarService.trackOut(request)
                if (!response.isSuccessful())
                {
                    String errorDescription = response.getExceptionData().getErrorDescription()
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }
            else if (wipFlag.equals("MoveOut"))
            {
                def request = new TiMoveOutRequest(NORMAL, container.getId())
                request.removeExecute()
                def response = camstarService.moveOut(request)
                if (!response.isSuccessful())
                {
                    String errorDescription = response.getExceptionData().getErrorDescription()
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }
        }
    }
}