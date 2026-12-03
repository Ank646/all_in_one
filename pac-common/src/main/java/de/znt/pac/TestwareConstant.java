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

package de.znt.pac;

public interface TestwareConstant
{
    //public static final String ARGUMENTS   = "Arguments";
    public static final String SRVNAME     = "srvname";
    public static final String CONTENT     = "Content";
    public static final String CONTENT_OUTPUT = "Content.Output";
    public static final String CONTENT_EXITCODE = "Content.ExitCode";
    public static final String CONTENT_ERROR = "Content.Error";

    public static final String DESCRIPTION = "Description";
    public static final String TW_FIELD_SCRIPT_NAME = "scriptname";
    public static final String TW_FIELD_ARGUMENTS = "arguments";
    public static final String TW_FIELD_ARGUMENTS_TWDB = "twDB";
  	public static final String TW_FIELD_ARGUMENTS_TWFLAG = "twFlag";
    public static  final String TW_FIELD_ARGUMENTS_TESTAREA = "testArea";
    public static final String TW_FIELD_ARGUMENTS_SETUPNAME = "setupName";
    public static final String TW_FIELD_ARGUMENTS_LOT = "lot";
    public static final String TW_FIELD_ARGUMENTS_TESTPROGRAM = "testProgram";
    public static final String TW_FIELD_ARGUMENTS_DIRECTORY = "directory";
    public static final String TW_FIELD_ARGUMENTS_SRCFACILITY = "srcFacility";
    public static final String SCRIPT_NAME_GET_CURRENT_WAFERS = "tw_get_current_wafers";
    public static final String SCRIPT_NAME_LOAD_PPO_DATA = "load_ppo_data";
    public static final String SCRIPT_NAME_HOST_ID = "tw_hostid";
    public static final String SCRIPT_NAME_PARSE_WAFER_ID = "tw_parse_waferid";
    public static final String SCRIPT_NAME_CONVERT_WAFER_MAP = "convert_wafermap";
    public static final String SCRIPT_NAME_GET_GECS = "tw_get_gecs";
    public static final String SCRIPT_NAME_AVI_WRAPPER = "avi_wrapper";
    public static final String SCRIPT_NAME_AVI_SHIFT_CHECK = "avi_shift_check";
    public static final String SCRIPT_NAME_GEN_AVI = "gen_avi";
    public static final String SCRIPT_NAME_TWSETUP_CPW = "get_twsetup_cpw";
    public static final String SCRIPT_NAME_LOCK_LOT = "lockLot";
}
