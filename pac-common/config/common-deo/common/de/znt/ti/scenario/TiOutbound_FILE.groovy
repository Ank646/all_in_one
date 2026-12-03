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

@DeoParameterRegistration(name = TiOutbound_FILE.NAME, type = TiOutbound_FILE.class)
class TiOutbound_FILE
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME = "TI-Outbound_FILE"

    public static final String TRIGGER_TRANSFER_FILE             = "TransferFile"
    public static final String TRIGGER_MOVE_FILE                 = "MoveFile"
    public static final String TRIGGER_MOVE_SMB_FILE             = "MoveSmbFile"
    public static final String TRIGGER_LIST_FILES                = "ListFiles"
    public static final String TRIGGER_READ_FILE                 = "ReadFile"
    public static final String TRIGGER_SAVE_FILE                 = "SaveFile"
    public static final String TRIGGER_DELETE_FILE               = "DeleteFile"
    public static final String TRIGGER_UN_TAR_ARCHIVE_FILE       = "UnTarArchiveFile"
    public static final String TRIGGER_UN_ZIP_ARCHIVE_FILE       = "UnZipArchiveFile"
    public static final String TRIGGER_IS_REMOTE_FILE_EXIST      = "IsFileExists"
    public static final String TRIGGER_COMPRESS_TAR_ARCHIVE_FILE = "CompressTarArchiveFile"
    public static final String TRIGGER_COMPRESS_ZIP_ARCHIVE_FILE = "CompressZipArchiveFile"
    public static final String TRIGGER_IS_REMOTE_FOLDER_EXIST    = "IsFolderExists"
    public static final String TRIGGER_CREATE_FOLDER             = "CreateFolder"

    public static final String BINDING_SOURCE             = "Source"
    public static final String BINDING_DESTINATION        = "Destination"
    public static final String BINDING_USER_NAME          = "UserName"
    public static final String BINDING_ENCRYPTED_PASSWORD = "EncryptedPassword"
    public static final String BINDING_FILE_NAME          = "FileName"
    public static final String BINDING_FILE_NAME_LIST     = "FileNameList"
    public static final String BINDING_FILE_CONTENT       = "FileContent"
    public static final String BINDING_EXTRACTED_FILES    = "ExtractedFiles"

    @DeoTrigger(id = TRIGGER_TRANSFER_FILE, category = CATEGORY_FILE, sortSequence = 1000,
        description = "This DEO trigger should be used for file transfer purposes",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleTransferFile(String source, String destination)
    {
        Map<String, Object> parameters = new HashMap<>()
        parameters.put(BINDING_SOURCE, source)
        parameters.put(BINDING_DESTINATION, destination)

        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_TRANSFER_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_MOVE_FILE, category = CATEGORY_FILE, sortSequence = 1001,
        description = "This DEO trigger should be used for moving a file to the archive",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleMoveFile(String source, String destination)
    {
        Map<String, Object> parameters = new HashMap<>()
        parameters.put(BINDING_SOURCE, source)
        parameters.put(BINDING_DESTINATION, destination)

        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_MOVE_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_MOVE_SMB_FILE, category = CATEGORY_FILE, sortSequence = 1002,
        description = "This DEO trigger should be used for moving an SMB file to the archive",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleMoveSmbFile(SmbFile source, SmbFile destination)
    {
        Map<String, Object> parameters = new HashMap<>()
        parameters.put(BINDING_SOURCE, source)
        parameters.put(BINDING_DESTINATION, destination)

        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_MOVE_SMB_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LIST_FILES, category = CATEGORY_FILE, sortSequence = 1003,
        description = "This DEO trigger should be used for listing files in shared folder",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleListFiles(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_LIST_FILES, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_READ_FILE, category = CATEGORY_FILE, sortSequence = 1004,
        description = "This DEO trigger should be used for read a file in shared folder",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleReadFile(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_READ_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SAVE_FILE, category = CATEGORY_FILE, sortSequence = 1005,
        description = "This DEO trigger should be used for save a file in shared folder",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSaveFile(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_SAVE_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_DELETE_FILE, category = CATEGORY_FILE, sortSequence = 1006,
        description = "This DEO trigger should be used for delete a file in shared folder",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleDeleteFile(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_DELETE_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_UN_TAR_ARCHIVE_FILE, category = CATEGORY_FILE, sortSequence = 1007,
        description = "This DEO trigger should be used for execute un-tar archive file in shared folder",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleUnTarArchiveFile(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_UN_TAR_ARCHIVE_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_UN_ZIP_ARCHIVE_FILE, category = CATEGORY_FILE, sortSequence = 1008,
        description = "This DEO trigger should be used for execute un-zip archive file in shared folder",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleUnZipArchiveFile(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_UN_ZIP_ARCHIVE_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_IS_REMOTE_FILE_EXIST, category = CATEGORY_FILE, sortSequence = 1009,
        description = "This DEO trigger should be used for validating if file exist in shared folder",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Boolean.class))
    public boolean handleValidateFileExistence(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_IS_REMOTE_FILE_EXIST, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_COMPRESS_TAR_ARCHIVE_FILE, category = CATEGORY_FILE, sortSequence = 1010,
        description = "This DEO trigger should be used for validating if file exist in shared folder",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleCompressTarArchiveFile(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_COMPRESS_TAR_ARCHIVE_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_COMPRESS_ZIP_ARCHIVE_FILE, category = CATEGORY_FILE, sortSequence = 1011,
        description = "This DEO trigger should be used for validating if file exist in shared folder",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleCompressZipArchiveFile(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_COMPRESS_ZIP_ARCHIVE_FILE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_IS_REMOTE_FOLDER_EXIST, category = CATEGORY_FILE, sortSequence = 1012,
            description = "This DEO trigger should be used for validating if folder exist in server",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Boolean.class))
    public boolean handleValidateFolderExistence(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_IS_REMOTE_FOLDER_EXIST, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_CREATE_FOLDER, category = CATEGORY_FILE, sortSequence = 1013,
            description = "This DEO trigger should be used for create the folder exist in server",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Boolean.class))
    public boolean handleCreateFolder(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_FILE, TRIGGER_CREATE_FOLDER, bindingMap)
    }
}
