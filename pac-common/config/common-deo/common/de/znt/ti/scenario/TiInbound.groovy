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

import de.znt.pac.deo.annotations.DeoCategory
import de.znt.pac.deo.annotations.DeoProvider
import groovy.transform.CompileStatic

@CompileStatic
@DeoProvider(id = TiInbound.PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
        categories = [
                @DeoCategory(id = TiInbound.CATEGORY_OPCENTER, sortSequence = 4251),
                @DeoCategory(id = TiInbound.CATEGORY_RMS, sortSequence = 4252),
                @DeoCategory(id = TiInbound.CATEGORY_TIMS, sortSequence = 4253),
                @DeoCategory(id = TiInbound.CATEGORY_GENERAL_AMQ, sortSequence = 4253),
                @DeoCategory(id = TiInbound.CATEGORY_AMHS_JOB, sortSequence = 4256),
                @DeoCategory(id = TiInbound.CATEGORY_MFA, sortSequence = 4257),
                @DeoCategory(id = TiInbound.CATEGORY_EPC, sortSequence = 4258),
                @DeoCategory(id = TiInbound.CATEGORY_EAP, sortSequence = 4259)
        ])
class TiInbound
        extends TiScenario
{
    public static final String PROVIDER = "TI-Inbound"
    public static final String CATEGORY_OPCENTER = "Opcenter"
    public static final String CATEGORY_RMS = "RMS"
    public static final String CATEGORY_FILE = "FILE"
    public static final String CATEGORY_TIMS = "TIMS"
    public static final String CATEGORY_AMHS_JOB = "AmhsJob"
    public static final String CATEGORY_GENERAL_AMQ = "GeneralAMQ"
    public static final String CATEGORY_MFA         = "MFA"
    public static final String CATEGORY_EPC         = "EPC"
    public static final String CATEGORY_EAP         = "EAP"

    public static final String BINDING_PARAMETERS           = "Parameters"
}
