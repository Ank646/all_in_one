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

package mvdb.MvdbGetMaterialSetup

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.mvdb.MvdbService
import de.znt.services.mvdb.operation.GetMaterialSetupRequest
import de.znt.services.mvdb.operation.schema.MaterialSetup
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external MVDB service to retrieve material setup for a tool in a specific area.<br/><br/>
It constructs a <b>GetMaterialSetupRequest</b> with parameters such as tool ID and area.
The response is processed to extract details including tool ID, area, and material setups with their specifications.
These values are then stored in a result map and returned for further use.
''')
class MvdbGetMaterialSetup_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "MvdbService")
    MvdbService mvdbService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Result")
    public Map execute()
    {
        def toolId = parameters.get("toolId")
        def area = parameters.get("area")

        def request = new GetMaterialSetupRequest()
        request.setToolId(toolId as String)
        request.setArea(area as String)
        request.generateResourcePath()

        def response = mvdbService.getMaterialSetup(request)
        def result = new HashMap<String, Object>()

        result.put("isSuccessful", response.isSuccessful())
        result.put("toolid", response.getToolid())
        result.put("area", response.getArea())

        if (response.getMaterialsetups() != null)
        {
            def setupList = new ArrayList<Map<String, Object>>()
            response.getMaterialsetups().each { MaterialSetup setup ->
                def setupMap = new HashMap<String, Object>()
                setupMap.put("displayName", setup.getDisplayName())
                setupMap.put("name", setup.getName())
                setupMap.put("occurrence", setup.getOccurrence())
                setupMap.put("order", setup.getOrder())

                if (setup.getSpecItems() != null)
                {
                    def specItemsMap = new HashMap<String, String>()
                    specItemsMap.put("primary", setup.getSpecItems().getPrimary())
                    specItemsMap.put("comparison", setup.getSpecItems().getComparison())
                    specItemsMap.put("validation", setup.getSpecItems().getValidation())
                    setupMap.put("specItems", specItemsMap)
                }

                if (setup.getValidationSetup() != null)
                {
                    def validationMap = new HashMap<String, String>()
                    validationMap.put("eparm", setup.getValidationSetup().getEparm())
                    validationMap.put("kparm", setup.getValidationSetup().getKparm())
                    validationMap.put("scannerOnly", setup.getValidationSetup().getScannerOnly())
                    validationMap.put("required", setup.getValidationSetup().getRequired())
                    validationMap.put("comparison", setup.getValidationSetup().getComparison())
                    validationMap.put("type", setup.getValidationSetup().getType())
                    validationMap.put("clear", setup.getValidationSetup().getClear())
                    validationMap.put("format", setup.getValidationSetup().getFormat())
                    setupMap.put("validationSetup", validationMap)
                }

                setupMap.put("value", setup.getValue())
                setupList.add(setupMap)
            }
            result.put("materialsetups", setupList)
        }

        if (!response.isSuccessful())
        {
            result.put("errorMessage", response.getErrorMessage())
        }

        return result
    }
}
