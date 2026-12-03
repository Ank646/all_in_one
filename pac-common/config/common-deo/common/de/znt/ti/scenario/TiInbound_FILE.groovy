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

package de.znt.ti.scenario

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import jcifs.smb.SmbFile

@DeoParameterRegistration(name = TiInbound_FILE.NAME, type = TiInbound_FILE.class)
class TiInbound_FILE
    extends TiInbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME                = "TI-Inbound_FILE"
    public static final String TRIGGER_FILE_POLLER = "FilePoller"
    public static final String BINDING_PARAMETERS  = "Parameters"

    @DeoTrigger(id = TRIGGER_FILE_POLLER, category = CATEGORY_FILE, sortSequence = 1000,
        description = "This DEO trigger activates when a file poller event occurs, handling a map of source and destination SmbFiles.",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleFilePoller(Map<SmbFile, SmbFile> parameter)
    {
        Map<SmbFile, SmbFile> parameters = new HashMap<>()
        for (Map.Entry<SmbFile, SmbFile> entry : parameter.entrySet())
        {
            parameters.put(entry.getKey(), entry.getValue())
        }

        def bindingMap = (HashMap<SmbFile, SmbFile>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_FILE_POLLER, bindingMap)
    }

}
