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

package opcenter.OpcenterGetLotCarrier

import de.znt.camstar.custom.service.TiLotCarriersSetupRequest
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to retrieve the carriers for a specific lot.<br/><br/>
It constructs a <b>TiLotCarriersSetupRequest</b> with the container ID. 
The response is processed to obtain the current lot carriers.
If the response indicates a failure, an error description is logged, and a <b>DeoExecutionException</b> is thrown.
The carriers is returned for further use.
''')
class OpcenterGetLotCarrier_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CCamstarService")
    CCamstarService camstarService

    @DeoExecute(input = ["TiContainer"], result = "CarrierId")
    public Iterator execute(TiContainer container)
    {
        def carrierName;
        def existingLoadedCarrierRequest = new TiLotCarriersSetupRequest(container.getId());
        def response = camstarService.tiLotCarrierSetupRequest(existingLoadedCarrierRequest);

        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def carriersItemIterator = response.getResponseData().getCurrentLotCarriers().getCurrentLotCarriersItems()
        if (!carriersItemIterator.hasNext() && TiConfig.inputCarrierRequired())
        {
            throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.OPCENTERGETLOTCARRIER_ERROR_MESSAGE, container.getId()))
        }

        return carriersItemIterator;
    }
}