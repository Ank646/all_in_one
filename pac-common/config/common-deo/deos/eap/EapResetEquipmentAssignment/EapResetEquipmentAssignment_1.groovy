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

package eap.EapResetEquipmentAssignment

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO resets the equipment assignment based on a time threshold.<br/><br/>
''')
class EapResetEquipmentAssignment_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipment)
        Long datetime = tiEquipmentWrapper.getEquipmentAssignmentDatetimeLong()

        if (datetime == null)
        {
            logger.warn("Last " + TiEquipmentWrapper.EQUIPMENT_ASSIGNMENT_DATETIME_LONG + " is null, skip reset EquipmentAssignment")
            return
        }

        int toleranceHour = TiConfig.getEqpAssignResetToleranceHour()
        long threshold = toleranceHour * 60 * 60 * 1000

        Date date = new Date()
        long currentDateTime = date.getTime()
        long differentInMillis = currentDateTime - datetime
        if (differentInMillis >= threshold)
        {
            tiEquipmentWrapper.resetEquipmentAssignment()
            logger.info("Reset EquipmentAssignment is completed")
        }
    }
}