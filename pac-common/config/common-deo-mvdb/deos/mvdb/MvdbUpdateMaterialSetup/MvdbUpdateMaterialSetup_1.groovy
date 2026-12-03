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

package mvdb.MvdbUpdateMaterialSetup

import com.fasterxml.jackson.databind.ObjectMapper
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.mvdb.MvdbService
import de.znt.services.mvdb.operation.UpdateMaterialSetupRequest
import de.znt.services.mvdb.operation.schema.MaterialSetup
import de.znt.services.mvdb.operation.schema.MaterialSetupUpdate
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external MVDB service to update material setup values for a tool in a specific area.<br/><br/>
It constructs an <b>UpdateMaterialSetupRequest</b> with parameters such as tool ID, area, and a list of material setup updates containing name and new values.
The response is processed to extract updated details including tool ID, area, and updated material setups with their specifications.
These values are then stored in a result map and returned for further use.
''')
class MvdbUpdateMaterialSetup_1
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
        def materialsetupsParam = parameters.get("materialSetups")

        def request = new UpdateMaterialSetupRequest()
        request.setToolId(toolId as String)
        request.setArea(area as String)

        if (materialsetupsParam != null)
        {
            def setupUpdateList = new ArrayList<MaterialSetupUpdate>()
            def objectMapper = new ObjectMapper()

            if (materialsetupsParam instanceof List)
            {
                materialsetupsParam.each { setupData ->
                    def setupUpdate = new MaterialSetupUpdate()
                    if (setupData instanceof Map)
                    {
                        Map dataMap = (Map) setupData
                        setupUpdate.setName(dataMap.get("name") as String)
                        setupUpdate.setValue(dataMap.get("value") as List<String>)
                    }
                    setupUpdateList.add(setupUpdate)
                }
            }

            request.setMaterialsetups(setupUpdateList)

            // Set request body as JSON
            def requestBody = new HashMap<String, Object>()
            requestBody.put("materialsetups", setupUpdateList)
            request.setRequestBody(objectMapper.writeValueAsString(requestBody))
        }

        request.generateResourcePath()

        def response = mvdbService.updateMaterialSetup(request)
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

                if (setup.getSpecItems() != null)
                {
                    def specItemsMap = new HashMap<String, String>()
                    specItemsMap.put("primary", setup.getSpecItems().getPrimary())
                    specItemsMap.put("comparison", setup.getSpecItems().getComparison())
                    specItemsMap.put("validation", setup.getSpecItems().getValidation())
                    setupMap.put("specItems", specItemsMap)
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
