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

@DeoParameterRegistration(name = TiOutbound_NonTestWare.NAME, type = TiOutbound_NonTestWare.class)
public class TiOutbound_NonTestWare
    extends TiOutbound
{
    public static final String NAME = "TI-Outbound_NonTestWare";

    public static final String TRIGGER_CONVERT_PROBER_MAP_TO_NAM_MAP = "ConvertProberMapToNamMap";
    public static final String TRIGGER_AUTO_DOWNLOAD_CM = "AutoDownloadCM";
    public static final String TRIGGER_COMBINE_FILE = "CombineFile";
    public static final String TRIGGER_FTP_FILE = "FtpFile";
    public static final String TRIGGER_GOOD_BAN = "GoodBan";
    public static final String TRIGGER_INK_MAP_MERGE = "InkMapMerge";
    public static final String TRIGGER_QA_SUPER_IMPOSE = "QaSuperImpose"

    @DeoTrigger(id = TRIGGER_CONVERT_PROBER_MAP_TO_NAM_MAP, category = CATEGORY_NONTESTWARE, sortSequence = 1000,
        description = "This DEO trigger should be used to convert prober maps to NAM maps",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleConvertProberMapToNamMap(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_NONTESTWARE, TRIGGER_CONVERT_PROBER_MAP_TO_NAM_MAP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_AUTO_DOWNLOAD_CM, category = CATEGORY_NONTESTWARE, sortSequence = 1001,
        description = "This DEO trigger should be used to automatically download control map files",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleAutoDownloadCM(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_NONTESTWARE, TRIGGER_AUTO_DOWNLOAD_CM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_COMBINE_FILE, category = CATEGORY_NONTESTWARE, sortSequence = 1002,
        description = "This DEO trigger should be used to combine files",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleCombineFile(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_NONTESTWARE, TRIGGER_COMBINE_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_FTP_FILE, category = CATEGORY_NONTESTWARE, sortSequence = 1003,
        description = "This DEO trigger should be used for FTP file operations",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleFtpFile(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_NONTESTWARE, TRIGGER_FTP_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GOOD_BAN, category = CATEGORY_NONTESTWARE, sortSequence = 1004,
        description = "This DEO trigger should be used to execute good ban operation",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleGoodBan(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_NONTESTWARE, TRIGGER_GOOD_BAN, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_INK_MAP_MERGE, category = CATEGORY_NONTESTWARE, sortSequence = 1005,
        description = "This DEO trigger should be used to merge ink map data",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleInkMapMerge(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_NONTESTWARE, TRIGGER_INK_MAP_MERGE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QA_SUPER_IMPOSE, category = CATEGORY_NONTESTWARE, sortSequence = 1006,
        description = "This DEO trigger should be used for QA superimposition tasks",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleQaSuperImpose(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_NONTESTWARE, TRIGGER_QA_SUPER_IMPOSE, bindingMap)
    }
}
