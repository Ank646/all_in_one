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

package de.znt.pac;

public interface TiCommonI18n
{
    /*
        //  DEO
        <DEOName>.<Error>.<ShortDescription>
        <DEOName>.<Message>.<ShortDescription>

        //  ESA
        <EsaServiceName>.<Error>.<ShortDescription>
        <EsaServiceName>.<Message>.<ShortDescription>

        //  UI
        <ViewName>.<Title>.<Message>
        <ViewName>.<Body>.<Message>
        <ViewName>.<Title>.<Error>.<ShortDescription>
        <ViewName>.<Body>.<Error>.<ShortDescription>
        <ViewName>.<Component>.<ShortDescription> : eg. TiDownloadRecipeView.SourceGrid.Button.OK
     */

    //  UI
    public static final String TITITLEBAR_TISTATUSBLOCK_CAPTION_E10STATE        = "TiTitleBar.TiStatusBlock.Caption.E10State";
    public static final String TITITLEBAR_TISTATUSBLOCK_CAPTION_CONNECTIONSTATE = "TiTitleBar.TiStatusBlock.ConnectionState.Caption";
    public static final String TITITLEBAR_TISTATUSBLOCK_CAPTION_CONTROLSTATE    = "TiTitleBar.TiStatusBlock.ControlState.Caption";
    public static final String TITITLEBAR_TISTATUSBLOCK_CAPTION_PROCESSSTATE    = "TiTitleBar.TiStatusBlock.ProcessState.Caption";
    public static final String TITITLEBAR_TISTATUSBLOCK_CAPTION_ACCESSMODE      = "TiTitleBar.TiStatusBlock.AccessMode.Caption";

    public static final String LISTCOMPONENT_CREATEJOB  = "ListComponent.CreateJob";
    public static final String LISTCOMPONENT_INPUTLOTID = "ListComponent.InputLotId";
    public static final String LISTCOMPONENT_OPERATORID = "ListComponent.OperatorId";

    public static final String LISTCOMPONENT_LABEL_LOTLIST  = "ListComponent.Label.LotList";
    public static final String LISTCOMPONENT_LABEL_PORTLIST = "ListComponent.Label.PortList";

    public static final String OPERATORMAINPAGE_TITLE_CREATEJOB = "OperatorMainPage.CreateJob.Title";
    public static final String OPERATORMAINPAGE_TITLE_DELETEJOB = "OperatorMainPage.DeleteJob.Title";
    public static final String OPERATORMAINPAGE_TITLE_UPDATEJOB = "OperatorMainPage.UpdateJob.Title";

    public static final String OPERATORMAINPAGE_TITLE_DELETECONFIRMATION = "OperatorMainPage.DeleteConfirmation.Title";
    public static final String OPERATORMAINPAGE_BODY_DELETECONFIRMATION  = "OperatorMainPage.DeleteConfirmation.Body";

    public static final String JOBDETAILCOMPONENT_BUTTON_START    = "JobDetailComponent.Button.Start";
    public static final String JOBDETAILCOMPONENT_BUTTON_MOVEOUT  = "JobDetailComponent.Button.MoveOut";
    public static final String JOBDETAILCOMPONENT_LABEL_LOADPORT  = "JobDetailComponent.Label.LoadPort";
    public static final String JOBDETAILCOMPONENT_LABEL_LOTINFO   = "JobDetailComponent.Label.LotInfo";
    public static final String JOBDETAILCOMPONENT_LABEL_SELECTJOB = "JobDetailComponent.Label.SelectedJob";

    public static final String JOBDETAILCOMPONENT_DATACOLLECTIONPLANNAME    = "JobDetailComponent.DataCollectionPlanName";
    public static final String JOBDETAILCOMPONENT_EQUIPMENTRECIPE           = "JobDetailComponent.EquipmentRecipe";
    public static final String JOBDETAILCOMPONENT_ID                        = "JobDetailComponent.Id";
    public static final String JOBDETAILCOMPONENT_NEXTSTEP                  = "JobDetailComponent.NextStep";
    public static final String JOBDETAILCOMPONENT_PROCESSSPEC               = "JobDetailComponent.ProcessSpec";
    public static final String JOBDETAILCOMPONENT_PROCESSTYPE               = "JobDetailComponent.ProcessType";
    public static final String JOBDETAILCOMPONENT_PRODUCT                   = "JobDetailComponent.Product";
    public static final String JOBDETAILCOMPONENT_RECIPE                    = "JobDetailComponent.Recipe";
    public static final String JOBDETAILCOMPONENT_STEP                      = "JobDetailComponent.Step";
    public static final String JOBDETAILCOMPONENT_WORKFLOW                  = "JobDetailComponent.Workflow";
    public static final String JOBDETAILCOMPONENT_QTY                       = "JobDetailComponent.Qty";
    public static final String JOBDETAILCOMPONENT_EQUIPMENTSELECTION        = "JobDetailComponent.EquipmentSelection";
    public static final String JOBDETAILCOMPONENT_TRANSLATEWIPFLAGSELECTION = "JobDetailComponent.TranslatedWIPFlagSelection";

    public static final String TIREDIRECTPACUISERVICEPAGE_REDIRECTPACUI_LABEL = "TiRedirectPacUIServicePage.RedirectPacUI.Label";

    public static final String COMMONUI_NOCONTAINER_ERROR = "CommonUI.NoContainer.Error";

    //  ESA
    public static final String RMS_ERROR_FIELDEMPTY            = "RMSException.MandatoryFieldIsEmpty";
    public static final String RMS_ERROR_UNDEFIENEDSERVICENAME = "RMSException.UndefinedServiceName";
    public static final String RMS_ERROR_RECIPENOTFOUND        = "RMSException.RecipeNotFoundAtEquipment";
    public static final String RMS_ERROR_REQUESTFAIL           = "RMSException.EquipmentRequest";
    public static final String RMS_ERROR_STATUSNOTSUCCESSFUL   = "RMSException.StatusNotSuccessful";

    public static final String OPCENTEREQUIPMENTSTATECHANGE_ERROR_MESSAGE            = "OpcenterEquipmentStateChange.Error.Message";
    public static final String OPCENTERGETLOTCARRIER_ERROR_MESSAGE                   = "OpcenterGetLotCarrier.Error.Message";
    public static final String OPCENTERLOTONHOLD_ERROR_MESSAGE                       = "OpcenterLotOnHold.Error.Message";
    public static final String OPCENTERMATERIALSETUP_ERROR_MESSAGE                   = "OpcenterMaterialSetup.Error.Message";
    public static final String OPCENTERQUERYMATERIALSETUPDETAILS_ERROR_MESSAGE       = "OpcenterQueryMaterialSetupDetails.Error.Message";
    public static final String OPCENTERQUERYWIPDATASETUPDETAILS_ERROR_MESSAGE        = "OpcenterQueryWipDataSetupDetails.Error.Message";
    public static final String OPCENTERSUBMITADHOCWIPDATA_ERROR_MESSAGE              = "OpcenterSubmitAdhocWipData.Error.Message";
    public static final String OPCENTERSUBMITWIPDATA_ERROR_CONTAINERISNULL           = "OpcenterSubmitWipData.Error.ContainerIsNull";
    public static final String OPCENTERSUBMITWIPDATA_ERROR_DATACOLLECTIONPLANISNULL  = "OpcenterSubmitWipData.Error.DataCollectionPlanIsNull";
    public static final String OPCENTERSUBMITWIPDATA_ERROR_OPERATORIDNOTSET          = "OpcenterSubmitWipData.Error.OperatorIdNotSet";
    public static final String OPCENTERWIPMAINMOVEIN_ERROR_MESSAGE                   = "OpcenterWIPMainMoveIn.Error.Message";
    public static final String OPCENTERWIPMAINMOVENONSTANDAR_ERROR_MESSAGE           = "OpcenterWIPMainMoveNonStandard.Error.Message";
    public static final String OPCENTERWIPMAINMOVEOUT_ERROR_MESSAGE                  = "OpcenterWIPMainMoveOut.Error.Message";
    public static final String OPCENTERWIPMAINTRACKIN_ERROR_MESSAGE                  = "OpcenterWIPMainTrackIn.Error.Message";
    public static final String OPCENTERWIPMAINTRACKOUT_ERROR_MESSAGE                 = "OpcenterWIPMainTrackOut.Error.Message";
    public static final String OPCENTEREQUIPMENTGETSTATUS_ERROR_MESRESPONSE          = "OpcenterEquipmentGetStatus.Error.MesResponse";
    public static final String OPCENTERGETLOTDATA_ERROR_MESSAGE                      = "OpcenterGetLotData.Error.Message";
    public static final String OPCENTERSUBMITCONSUMEMATERIALS_ERROR_OPERATORIDNOTSET = "OpcenterSubmitConsumeMaterials.Error.OperatorIdNotSet";

    //  DEO
    public static final String SECSS2F21SENDREMOTECOMMAND_ERROR_MESSAGE   = "SecsS2F21SendRemoteCommand.Error.Message";
    public static final String SECSS2F41SENDREMOTECOMMAND_ERROR_PPSELECT  = "SecsS2F41SendRemoteCommand.SelectProcessProgram.Error.Message";
    public static final String SECSS2F41SENDREMOTECOMMAND_ERROR_STARTEQP  = "SecsS2F41SendRemoteCommand.StartEquipment.Error.Message";
    public static final String SECSS2F41SENDREMOTECOMMAND_ERROR_STOPQEP   = "SecsS2F41SendRemoteCommand.StopEquipment.Error.Message";
    public static final String SECSS2F41SENDREMOTECOMMAND_ERROR_RESETSTAT = "SecsS2F41SendRemoteCommand.ResetStatistic.Error.Message";
    public static final String SECSS2F41SENDREMOTECOMMAND_ERROR_GENERAL   = "SecsS2F41SendRemoteCommand.Error.Message";

    public static final String EAPVALIDATECONTROLSTATE_ERROR_NOCONNECTION = "EapValidateControlState.Error.NoConnection";

    public static final String EAPVALIDATECONTROLSTATE_ERROR_NOTREMOTE = "EapValidateControlState.Error.NotRemote";

    public static final String SECSVALIDATECONTROLSTATE_ERROR_MESSAGE = "SecsValidateControlState.Error.Message";

    public static final String SECSS3F25RESERVEATPORT_ERROR_MESSAGE = "SecsS3F25ReserveAtPort.Error.Message";

    public static final String SECSS7F1PROCESSPROGRAMLOADINQUIRE_ERROR_MESSAGE = "SecsS7F1ProcessProgramLoadInquire.Error.Message";
    public static final String SECSS7F3DOWNLOADPROCESSPROGRAM_ERROR_MESSAGE    = "SecsS7F3DownloadProcessProgram.Error.Message";
    public static final String SECSS7F17DELETEPROCESSPROGRAM_ERROR_MESSAGE     = "SecsS7F17DeleteProcessProgram.Error.Message";

    public static final String EAPREQUESTPROCESSJOBCREATION_ERROR_CJOBSPACE = "EapRequestControlJobCreation.Error.ControlJobSpaceNotAvailable";
    public static final String EAPREQUESTPROCESSJOBCREATION_ERROR_PJOBSPACE = "EapRequestProcessJobCreation.Error.ProcessJobSpaceNotAvailable";

    public static final String EAPREQUESTPROCESSJOBCREATION_ERROR_PJOBCREATE = "EapRequestProcessJobCreation.Error.ProcessJobCreateFail";
    public static final String SECSS16F5PROCEESSJOBCOMMAND_ERROR_PJCOMMAND   = "SecsS16F5ProcessJobCommand.Error.ProcessJobCommandFail";

    public static final String SECSS16F27CONTROLJOBCOMMANDREQUEST_MESSAGE_ERROR = "SecsS16F27ControlJobCommandRequest.Error.Message";
    public static final String SECSS14F9CREATECONTROLJOB_MESSAGE_ERROR          = "SecsS14F9CreateControlJob.Error.Message";
    public static final String EAPREQUESTCONTROLJOBCREATE_MESSAGE_ERROR         = "EapRequestControlJobCreate.Error.Message";

    public static final String EAPCREATEJOBANDUPDATECONTAINER_CARRIERIDNULLERROR_MESSAGE = "EapCreateJobAndUpdateContainer.CarrierIdNullError.Message";

    public static final String SECSHANDLESECSS14F1GETCALIBRATIONDATA_STRIPMAPISEMPTYLISTERROR_MESSAGE         = "SecsHandleSecsS14F1GetCalibrationData.StripMapIsEmptyListError.Message";
    public static final String SECSHANDLESECSS14F1GETCALIBRATIONDATA_STRIPMAPIDISINVALIDERROR_MESSAGE         = "SecsHandleSecsS14F1GetCalibrationData.StripMapIdIsInvalidError.Message";
    public static final String SECSHANDLESECSS14F1GETCALIBRATIONDATA_REQUESTEMPTYCALIBRATIONDATAERROR_MESSAGE = "SecsHandleSecsS14F1GetCalibrationData.RequestEmptyCalibrationDataError.Message";
    public static final String SECSHANDLESECSS14F1GETCALIBRATIONDATA_UNABLEGETCALIBRATIONDATAERROR_MESSAGE    = "SecsHandleSecsS14F1GetCalibrationData.UnableGetCalibrationDataError.Message";
    public static final String SECSHANDLESECSS14F1GETCALIBRATIONDATA_STRIPMAPDATAISNULLERROR_MESSAGE          = "SecsHandleSecsS14F1GetCalibrationData.StripMapDataIdIsNullError.Message";
    public static final String SECSHANDLESECSS14F1GETCALIBRATIONDATA_EQUIPMENTSTRIPIDNOTMATCHERROR_MESSAGE    = "SecsHandleSecsS14F1GetCalibrationData.EquipmentStripIdNotMatchError.Message";
    public static final String SECSHANDLESECSS14F1GETCALIBRATIONDATA_FAILTOFINDCONTAINERSTRIPIDERROR_MESSAGE  = "SecsHandleSecsS14F1GetCalibrationData.FailToFindContainerStripIdError.Message";

    public static final String SECSHANDLES6F1TRACEREPORT_FAILFINDTHESECSZMODELTYPES_MESSAGE = "SecsHandleS6F1TraceReport.FailFindTheSecsZModelTypes.Message";
    public static final String SECSHANDLES6F1TRACEREPORT_FAILCONSTRUCTTRACESDATA_MESSAGE    = "SecsHandleS6F1TraceReport.FailConstructTracesData.Message";
    public static final String SECSHANDLES6F1TRACEREPORT_S6F1TRACEREPORTERROR_MESSAGE       = "SecsHandleS6F1TraceReport.S6F1TraceReportError.Message";

    public static final String SECSHANDLES7F5DOWNLOADPROCESSPROGRAMREQUEST_ERROR_MESSAGE = "SecsHandleS7F5DownloadProcessProgram.Error.Message";

    public static final String SECSREQUESTLOADEDPROCESSPROGRAM_FAILTOQUERYVARIABLEVALUEERROR_MESSAGE = "SecsRequestLoadedProcessProgram.FailToQueryVariableValueError.Message";

    public static final String SECSPERFORMPROCESSPROGRAMSELECTION_NOTALLOWDELETEPROCESSPROGRAMERROR_MESSAGE = "SecsPerformProcessProgramSelection.NotAllowDeleteProcessProgramError.Message";
    public static final String SECSPERFORMPROCESSPROGRAMSELECTION_FAILTOGETRECIPEBODYFROMJOBERROR_MESSAGE   = "SecsPerformProcessProgramSelection.FailToGetRecipeBodyFromJobError.Message";
    public static final String SECSPERFORMPROCESSPROGRAMSELECTION_RECIPELOADTOEQPINFO_MESSAGE               = "SecsPerformProcessProgramSelection.RecipeLoadToEqpInfo.Message";

    public static final String SECSS2F21SENDREMOTECOMMAND_REJECTED_MESSAGE = "SecsS2F21SendRemoteCommand.Message.Error";

    public static final String SECSS2F31SETEQUIPMENTTIME_ERROR_MESSAGE = "SecsS2F31SetEquipmentTime.Error.Message";

    public static final String VALIDATECOMPLETELOT_FAILTOCOMPLETELOTERROR_MESSAGE = "ValidateCompleteLot.FailToCompleteLotError.Message";

    public static final String EAPSTARTEQUIPMENTTRACEDATA_FAILTOFINDCONTAINERIDERROR_MESSAGE = "EapStartEquipmentTraceData.FailToFindContainerIdError.Message";
    public static final String EAPSTARTEQUIPMENTTRACEDATA_FAILTOFINDSCHEMAERROR_MESSAGE      = "EapStartEquipmentTraceData.FailToFindSchemaError.Message";
    public static final String EAPSTARTEQUIPMENTTRACEDATA_FAILTOFINDSCHEMAITEMERROR_MESSAGE  = "EapStartEquipmentTraceData.FailToFindSchemaItemError.Message";

    public static final String EAPSTOPEQUIPMENTTRACEDATA_FAILTOFINDSCHEMAITEMERROR_MESSAGE           = "EapStopEquipmentTraceData.FailToFindSchemaItemError.Message";
    public static final String EAPSTOPEQUIPMENTTRACEDATA_FAILTOFINDSTARTLOTEVENTCOMMANDERROR_MESSAGE = "EapStopEquipmentTraceData.FailToFindStartLotEventCommandError.Message";

    public static final String EAPVALIDATECOORDINATEDEXECUTIONREQUEST_REQUEST_PENDING_MESSAGE = "EapValidateCoordinatedExecutionRequest.RequestPending.Message";
    public static final String EAPSETUPSELECTEDRECIPE                                         = "EapSetupSelectedRecipe.Error.Message";

    public static final String EAPRESOLVELOTID_ERROR_LOTNOTFOUND = "EapResolveLotId.Error.LotNotFound";
    public static final String EAPRESOLVELOTID_ERROR_LOTEXIST    = "EapResolveLotId.Error.LotExist";

    public static final String EAPQUERYCONTAINERDETAILS_ERROR_LOTONHOLD    = "EapQueryContainerDetails.Error.LotIsOnHoldError";
    public static final String EAPQUERYCONTAINERDETAILS_ERROR_LOTINPROCESS = "EapQueryContainerDetails.Error.LotIsProcessedError";

    public static final String EAPVALIDATERMSRECIPEAVAILABILITY_ERROR_FAILTOGETRECIPE     = "EapValidateRMSRecipeAvailability.Error.FailToRetrieveContainerRecipe";
    public static final String EAPVALIDATERMSRECIPEAVAILABILITY_ERROR_FAILTOGETRECIPEBODY = "EapValidateRMSRecipeAvailability.Error.FailToGetRecipeBodyFromRMS";

    public static final String EAPVALIDATEISMACHINEIDLE_ERROR_MESSAGE = "EapValidateIsMachineIdle.Error.Message";

    public static final String EAPVALIDATERECIPEPARAMETER_ERROR_PARAMETERSIZEDIFFERENT = "EapValidateRecipeParameter.Error.ParameterSizeDifferent";
    public static final String EAPVALIDATERECIPEPARAMETER_ERROR_PARAMETERNOTFOUND      = "EapValidateRecipeParameter.Error.ParameterNotFound";
    public static final String EAPVALIDATERECIPEPARAMETER_ERROR_VALUEMISMATCH          = "EapValidateRecipeParameter.Error.ValueNotSame";

    public static final String EAPUPDATECONTROLSTATE_ERROR_MESSAGE = "EapUpdateControlState.Error.Message";

    public static final String JCIFSTRANSFERFILE_ERROR_MESSAGE = "JcifsTransferFile.Error.Message";

    public static final String TIMSSENDALARMDETAILS_ERROR_MESSAGE = "TimsSendAlarmDetails.Error.Message";
    public static final String TIMSSENDENDBATCH_ERROR_MESSAGE     = "TimsSendEndBatch.Error.Message";
    public static final String TIMSSENDENDLOT_ERROR_MESSAGE       = "TimsSendEndLot.Error.Message";
    public static final String TIMSSENDENDTRACE_ERROR_MESSAGE     = "TimsSendEndTrace.Error.Message";
    public static final String TIMSSENDSTARTBATCH_ERROR_MESSAGE   = "TimsSendStartBatch.Error.Message";
    public static final String TIMSSENDSTARTLOT_ERROR_MESSAGE     = "TimsSendStartLot.Error.Message";
    public static final String TIMSSENDSTARTTRACE_ERROR_MESSAGE   = "TimsSendStartTrace.Error.Message";
    public static final String TIMSSENDTRACEDATA_ERROR_MESSAGE    = "TimsSendTraceData.Error.Message";

    public static final String EAPHANDLERESOURCESTATEDETAILS_ERROR_EQUIPMENTPORTRESOURCENOTFOUND = "EapHandleResourceStateDetails.Error.EquipmentPortResourceNotFound";
    public static final String EAPHANDLERESOURCESTATEDETAILS_ERROR_EQUIPMENTSUBRESOURCENOTFOUND  = "EapHandleResourceStateDetails.Error.EquipmentSubResourceNotFound";
    public static final String EAPHANDLERESOURCESTATEDETAILS_ERROR_EQUIPMENTPORTRESOURCENOTTALLY = "EapHandleResourceStateDetails.Error.EquipmentPortResourceNotTally";
    public static final String EAPHANDLERESOURCESTATEDETAILS_ERROR_EQUIPMENTSUBRESOURCENOTTALLY  = "EapHandleResourceStateDetails.Error.EquipmentSubResourceNotTally";

    public static final String EAPHANDLEOPCENTEREQPSTATECHANGED_ERROR_PARENTRESOURCENAMENOTMATCH = "EapHandleOpcenterEqpStateChanged.Error.ParentResourceNameNotMatch";

}
