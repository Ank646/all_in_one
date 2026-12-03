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

package delegate.FILE_MoveFile

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_FILE
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the task of moving a file from a source to a destination to the <b>FILE</b> outbound trigger
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_FILE.TRIGGER_MOVE_FILE, category = TiOutbound.CATEGORY_FILE, provider = TiOutbound.PROVIDER)
    ])
class FILE_MoveFile_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_FILE")
    TiOutbound_FILE tiOutbound

    @DeoBinding(id = "Source")
    String source

    @DeoBinding(id = "Destination")
    String destination

    @DeoExecute
    public void execute()
    {
        tiOutbound.handleMoveFile(source, destination)
    }
}