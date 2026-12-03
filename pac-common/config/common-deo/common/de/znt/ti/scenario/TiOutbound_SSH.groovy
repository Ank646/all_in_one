package de.znt.ti.scenario;

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger

@DeoParameterRegistration(name = TiOutbound_SSH.NAME, type = TiOutbound_SSH.class)
class TiOutbound_SSH
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME = "TI-Outbound_SSH"

    public static final String TRIGGER_SSH                             = "ExecuteSSH"
    public static final String TRIGGER_LIST_FILES_SFTP                 = "ListFilesSFTP"
    public static final String TRIGGER_RETRIEVE_FILES_SFTP             = "RetrieveFilesSFTP"
    public static final String TRIGGER_RETRIEVE_AND_ARCHIVE_FILES_SFTP = "RetrieveAndArchiveFilesSFTP"
    public static final String TRIGGER_SEND_FILES_SFTP                 = "SendFilesSFTP"

    public static final String BINDING_HOST         = "Host"
    public static final String BINDING_PORT         = "Port"
    public static final String BINDING_USER_NAME    = "UserName"
    public static final String BINDING_PASSWORD     = "Password"
    public static final String BINDING_SSH_KEY      = "SSHKey"
    public static final String BINDING_EXEC_CMD     = "ExecCmd"
    public static final String BINDING_REMOTE_DIR   = "RemoteDir"
    public static final String BINDING_REMOTE_FILES = "RemoteFiles"
    public static final String BINDING_ARCHIVE_DIR  = "ArchiveDir"
    public static final String BINDING_FILE_CONTENT = "FileContent"
    public static final String BINDING_TIMEOUT_SEC  = "TimeoutInSec"
    public static final String BINDING_CMD_REPLY    = "CmdReply"
    public static final String BINDING_EXIT_STATUS  = "ExitStatus"

    @DeoTrigger(id = TRIGGER_SSH, category = CATEGORY_SSH, sortSequence = 1000,
        description = "This DEO trigger should be used for performing SSH",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleExecuteSSH(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SSH, TRIGGER_SSH, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LIST_FILES_SFTP, category = CATEGORY_SSH, sortSequence = 1001,
            description = "This DEO trigger should be used for listing files through SFTP",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleListFileSFTP(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SSH, TRIGGER_LIST_FILES_SFTP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_RETRIEVE_FILES_SFTP, category = CATEGORY_SSH, sortSequence = 1002,
            description = "This DEO trigger should be used for retrieving files through SFTP",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleRetrieveFileSFTP(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SSH, TRIGGER_RETRIEVE_FILES_SFTP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_RETRIEVE_AND_ARCHIVE_FILES_SFTP, category = CATEGORY_SSH, sortSequence = 1003,
            description = "This DEO trigger should be used for retrieving and archiving files through SFTP",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleRetrieveAndArchiveFileSFTP(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SSH, TRIGGER_RETRIEVE_AND_ARCHIVE_FILES_SFTP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_FILES_SFTP, category = CATEGORY_SSH, sortSequence = 1004,
            description = "This DEO trigger should be used for sending files through SFTP",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleSendFileSFTP(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SSH, TRIGGER_SEND_FILES_SFTP, bindingMap)
    }
}
