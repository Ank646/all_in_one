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

package secs.SecsS2F31SetEquipmentTime

import de.znt.pac.PacConfig
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.data.SecsTimeFormat
import de.znt.services.secs.dto.S2F31DateAndTimeSetRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sets the equipment time directly using the SECS/GEM service.<br/><br/>
It performs the following steps:
<ul>
    <li>Retrieves the time format from the configuration (either 12-byte or 16-byte format).</li>
    <li>Gets the current date and formats it according to the specified time format.</li>
    <li>Creates an <b>S2F31DateAndTimeSetRequest</b> with the formatted time and sends it to the equipment.</li>
    <li>If the response indicates an error (non-zero acknowledgment), an error message is logged, and an exception is thrown.</li>
</ul>
''')
class SecsS2F31SetEquipmentTime_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)
        
        String timeFormat = PacConfig.getStringProperty("Secs.TimeFormat.Byte", "16")

        def date = new Date()

        String time = ""

        if (timeFormat.equals("12"))
        {
            time = SecsTimeFormat.format12Byte(date)
        }
        else
        {
            time = SecsTimeFormat.format16Byte(date)
        }

        def request = new S2F31DateAndTimeSetRequest(time)
        def response = secsGemService.sendS2F31DateAndTimeSetRequest(request)
        if (response.getTIACK() != 0x00)
        {
            String errorDescription = PacAllI18n.localize(TiCommonI18n.SECSS2F31SETEQUIPMENTTIME_ERROR_MESSAGE)
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }
    }
}