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

package NonTestWareSoapTest

import de.znt.pac.NonTestwareConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_NonTestWare
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO executes a series of non-Testware commands.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Constructs parameters and delegates the following commands to the <b>TestWare</b> outbound trigger:
        <ul>
            <li>AutoDownloadCM</li>
            <li>ConvertProberMapToNamMap</li>
            <li>CombineFile</li>
            <li>FtpFile</li>
            <li>GoodBan</li>
            <li>InkMapMerge</li>
            <li>QaSuperImpose</li>
        </ul>
    </li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_NonTestWare.TRIGGER_AUTO_DOWNLOAD_CM, category = TiOutbound.CATEGORY_NONTESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_NonTestWare.TRIGGER_CONVERT_PROBER_MAP_TO_NAM_MAP, category = TiOutbound.CATEGORY_NONTESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_NonTestWare.TRIGGER_COMBINE_FILE, category = TiOutbound.CATEGORY_NONTESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_NonTestWare.TRIGGER_FTP_FILE, category = TiOutbound.CATEGORY_NONTESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_NonTestWare.TRIGGER_GOOD_BAN, category = TiOutbound.CATEGORY_NONTESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_NonTestWare.TRIGGER_INK_MAP_MERGE, category = TiOutbound.CATEGORY_NONTESTWARE, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_NonTestWare.TRIGGER_QA_SUPER_IMPOSE, category = TiOutbound.CATEGORY_NONTESTWARE, provider = TiOutbound.PROVIDER)
    ])
class NonTestWareSoapTest_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_NonTestWare")
    TiOutbound_NonTestWare tiOutbound

    @DeoExecute
    public void execute()
    {
        Map<String, Object> parameters1 = new HashMap<>()
        parameters1.put(NonTestwareConstant.PROBER_FOLDER, "Test")
        parameters1.put(NonTestwareConstant.CONTROL_MAP, "Test")
        String autoDownloadCMResult = tiOutbound.handleAutoDownloadCM(parameters1)

        Map<String, Object> parameters2 = new HashMap<>()
        parameters2.put(NonTestwareConstant.STR_DIERUN, "Test")
        parameters2.put(NonTestwareConstant.STR_WAFER_NO, "Test")
        parameters2.put(NonTestwareConstant.STR_PROBER, "Test")
        parameters2.put(NonTestwareConstant.STR_ACC_BIN1, "Test")
        parameters2.put(NonTestwareConstant.STR_ACC_BIN2, "Test")
        parameters2.put(NonTestwareConstant.BOOL_SBL, "Test")
        parameters2.put(NonTestwareConstant.STR_RENAME_DIERUN, "Test")
        parameters2.put(NonTestwareConstant.BOOL_AUGUSTECH, "Test")
        parameters2.put(NonTestwareConstant.BOOL_NINJA, "Test")
        parameters2.put(NonTestwareConstant.STR_AUGUSTECH_MAP, "Test")
        parameters2.put(NonTestwareConstant.STR_INSP_MAP_NAME, "Test")
        parameters2.put(NonTestwareConstant.STR_INSP_MAP_PATH, "Test")
        parameters2.put(NonTestwareConstant.BOOL_OREJ, true)
        parameters2.put(NonTestwareConstant.STR_TESTER_ID, "Test")
        parameters2.put(NonTestwareConstant.BOOL_SKIP_CM, true)
        parameters2.put(NonTestwareConstant.STR_SCRIBE, "Test")
        String convertProberMapToNamMapResult = tiOutbound.handleConvertProberMapToNamMap(parameters2)

        Map<String, Object> parameters3 = new HashMap<>()
        parameters3.put(NonTestwareConstant.SOURCE_FOLDER, "Test")
        parameters3.put(NonTestwareConstant.ORIGINAL_FILE_NAME, "Test")
        parameters3.put(NonTestwareConstant.FINAL_PATH_FILE_NAME, "Test")
        parameters3.put(NonTestwareConstant.FILE_TYPE, "Test")
        String combineFileResult = tiOutbound.handleCombineFile(parameters3)

        Map<String, Object> parameters4 = new HashMap<>()
        parameters4.put(NonTestwareConstant.FTP_DIR, "Test") as String
        parameters4.put(NonTestwareConstant.UPLOAD_FILE_NAME, "Test") as String
        parameters4.put(NonTestwareConstant.DEST_FILE_NAME, "Test") as String
        String ftpFileResult = tiOutbound.handleFtpFile(parameters4)

        Map<String, Object> parameters5 = new HashMap<>()
        parameters5.put(NonTestwareConstant.STR_DIERUN, "Test")
        parameters5.put(NonTestwareConstant.STR_WAFER_NO, "Test")
        parameters5.put(NonTestwareConstant.INT_TYPE, 1)
        String goodBanResult = tiOutbound.handleGoodBan(parameters5)

        Map<String, Object> parameters6 = new HashMap<>()
        parameters6.put(NonTestwareConstant.INCOMING_FAB_MAP, "Test")
        parameters6.put(NonTestwareConstant.PROBE_PATH, "Test")
        parameters6.put(NonTestwareConstant.PROBE_MAP, "Test")
        parameters6.put(NonTestwareConstant.DEST_PATH, "Test")
        String inkMapMergeResult = tiOutbound.handleInkMapMerge(parameters6)

        Map<String, Object> parameters7 = new HashMap<>()
        parameters7.get(NonTestwareConstant.ACTUAL_DIERUN, "Test")
        parameters7.get(NonTestwareConstant.LOT, "Test")
        parameters7.get(NonTestwareConstant.WAFER_ID, "Test")
        String qaSuperImposeResult = tiOutbound.handleQaSuperImpose(parameters7)
    }
}