/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package eap.EapFilterChamberToValidate

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO filters out the list of chambers to validate based on subrecipe defined in recipe modeling.<br/><br/>
If subrecipe is not defined, all chambers will be added to the list for validation.<br/><br/>
If a subrecipe defined requires a chamber that is not available, an exception will be thrown.<br/><br/>
The list of chambers to be validated will be set to TiProcessJob domain object that is being used during Track In transaction.
''')
class EapFilterChamberToValidate_1
{
    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob tiProcessJob

    @DeoExecute
    public void execute()
    {
        Map<String, Boolean> chambersToCheck = new HashMap<>()
        def checkAllChambers = false
        tiProcessJob.getContainers().each {tiContainer ->
            if (!checkAllChambers)
            {
                def subRecipes = tiContainer.getSubRecipe()
                checkAllChambers = subRecipes.size() <= 0
                if (!checkAllChambers)
                {
                    subRecipes.each {subRecipe ->
                        chambersToCheck.put(subRecipe.getLogicalId(), true)
                    }
                }
            }
        }

        equipment.getSubResources().each {chamber ->
            def chamberId = chamber.getId()
            def logicalId = chamber.getPropertyContainer().getString("LogicalId", "")
            if (checkAllChambers || chambersToCheck.getOrDefault(logicalId, false))
            {
                tiProcessJob.addChildEquipmentId(chamberId)
                chambersToCheck.remove(logicalId)
            }
        }

        if (!checkAllChambers && chambersToCheck.size() > 0)
        {
            def missingChambers = ""
            chambersToCheck.entrySet().forEach {it ->
                missingChambers = missingChambers + "," + it.getKey()
            }
            missingChambers = missingChambers.substring(1)
            throw new DeoExecutionException("Equipment does not have required chamber(s) '$missingChambers' to process the recipe modeled")
        }
    }
}