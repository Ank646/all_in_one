package de.znt.services.sms;

public interface SmsConstant {

    // ============================================
    // Request/Input Parameters
    // ============================================
    public static final String LOT_ID = "lot";
    public static final String LOGPOINT = "logpt";
    public static final String OPERATION = "opn";
    public static final String OPERATOR = "opr";
    public static final String SHIFT = "shf";
    public static final String EQUIPMENT = "eq";
    public static final String DATE_TIME = "dt";
    public static final String FILE = "file";
    public static final String REQUEST = "request";
    public static final String PASSWORD = "password";
    public static final String NOTIFY = "notify";

    // ============================================
    // Data Type Identifiers
    // ============================================
    public static final String PARAMETER_INDEX = "pindex";
    public static final String ATTRIBUTE = "attr";
    public static final String ASCII = "asc";
    public static final String INTEGER = "int";
    public static final String FLOAT = "fl";
    public static final String EXPONENT = "exp";

    // ============================================
    // Entity Identifiers
    // ============================================
    public static final String ENTITY_ID = "id";
    public static final String ENTITY_TYPE = "type";
    public static final String ENTITY_STATE = "state";
    public static final String ENTITY_STATE_TYPE = "statetype";
    public static final String ITEM = "item";
    public static final String ITEM_ID = "itemid";
    public static final String ITEM_TYPE = "itemtype";

    // ============================================
    // Lot Information
    // ============================================
    public static final String LOT_NUMBER = "lotnum";
    public static final String LOT_STATE = "lotstate";
    public static final String SUBLOT = "sublot";
    public static final String LOT_CUMULATIVE_AGE = "lotcumage";
    public static final String LOG_POINT_CUMULATIVE_AGE = "logptcumage";

    // ============================================
    // Equipment/Machine Information
    // ============================================
    public static final String EQUIPMENT_STATUS = "eqsta";
    public static final String EQUIPMENT_STATE = "eqstate";
    public static final String EQUIPMENT_TYPE = "eqtype";
    public static final String CAPACITY = "cap";
    public static final String NUMBER_OF_EQUIPMENT = "numeq";
    public static final String MEAN_TIME_TO_REPAIR = "MTTR";
    public static final String MEAN_TIME_BETWEEN_FAILURES = "MTBF";
    public static final String DUE_DATE = "DUE";
    public static final String DAILY_DATABASE_PM = "DDBPm";
    public static final String PM_STATE = "PMstate";

    // ============================================
    // Device Information
    // ============================================
    public static final String DEVICE_ID = "devid";
    public static final String DEVICE_TYPE = "devtype";
    public static final String DEVICE_ALIAS = "Device Alias";
    public static final String DEVICE_STATUS = "Device Status";
    public static final String ROUTING = "Routing";
    public static final String MKT_ALIAS = "MKTALIAS";

    // ============================================
    // Template Information
    // ============================================
    public static final String TEMPLATE = "template";
    public static final String TEMPLATE_ID = "id";
    public static final String TEMPLATE_REVISION = "templaterev";
    public static final String TEMPLATE_DATE_TIME = "templatedt";
    public static final String TEMPLATE_DATE = "templatedate";

    // ============================================
    // Recipe Information
    // ============================================
    public static final String RECIPE = "recipe";
    public static final String RECIPE_REVISION = "reciperev";
    public static final String RECIPE_DATE = "recipedt";

    // ============================================
    // Specification Information
    // ============================================
    public static final String SPEC_ID = "specid";
    public static final String SPEC_LOT = "speclot";
    public static final String SPEC_REVISION = "specrev";
    public static final String SPEC_DATE = "specdt";

    // ============================================
    // Operation Information
    // ============================================
    public static final String OPERATION_TYPE = "opntype";
    public static final String OPERATION_DESCRIPTION = "opndesc";
    public static final String NEXT_OPERATION = "nopn";

    // ============================================
    // Log Point Information
    // ============================================
    public static final String LOG_POINT_DESCRIPTION = "logptdesc";
    public static final String NEXT_LOG_POINT = "nxtlogpt";
    public static final String NEXT_LOG_POINT_DESCRIPTION = "nxtlogptdesc";

    // ============================================
    // Time Fields
    // ============================================
    public static final String TIME = "time";
    public static final String TIME_LOG_POINT = "timelogpt";
    public static final String TIME_LOG_POINT_DESCRIPTION = "timelogptdesc";
    public static final String TIME_OPERATION = "timeopn";
    public static final String TIME_OPERATION_DESCRIPTION = "timeopndesc";

    // ============================================
    // Quantity/Count Fields
    // ============================================
    public static final String NUMBER_OF_SLICES = "numslice";
    public static final String NUMBER_OF_GEBS = "numGEBs";
    public static final String NUMBER_OF_PGEBS = "numPGEBs";
    public static final String SLICE_USED = "slused";
    public static final String SLICE_PASSED = "slpassed";
    public static final String BAR_USED = "barused";
    public static final String BAR_PASSED = "barpassed";
    public static final String PARTIAL_BAR_USED = "pbarused";
    public static final String PARTIAL_BAR_PASSED = "pbarpassed";

    // ============================================
    // Unit of Measure Fields
    // ============================================
    public static final String SLICE_UNIT_OF_MEASURE = "slice/UOM1";
    public static final String GEB_UNIT_OF_MEASURE = "geb/UOM2";
    public static final String PGEB_UNIT_OF_MEASURE = "pgeb/UOM3";

    // ============================================
    // Flag Fields
    // ============================================
    public static final String MIX_FLAG = "mixflag";
    public static final String BELOW_LIMIT_FLAG = "BLWflag";
    public static final String KEEP_OUT_FLAG = "kof";
    public static final String HOLD_FLAG = "hflg";
    public static final String SWR_FLAG = "swrflg";
    public static final String TRACE_FLAG = "traceflg";
    public static final String PRIORITY_FLAG = "priorityflg";
    public static final String COMMENT_FLAG = "comtflg";
    public static final String LOGIN_FLAG = "loginflg";
    public static final String SPC_FLAG = "spcflg";
    public static final String MANUFACTURING_FLAG = "mfg";

    // ============================================
    // Code Fields
    // ============================================
    public static final String CODE1 = "code1";
    public static final String CODE2 = "code2";
    public static final String CODE3 = "code3";
    public static final String CODE4 = "code4";
    public static final String CODE5 = "code5";
    public static final String ISC_CODE = "isccode";

    // ============================================
    // Comment Fields
    // ============================================
    public static final String COMMENT = "comment";
    public static final String COMMENT1 = "com.1";
    public static final String COMMENT2 = "com.2";
    public static final String COMMENT3 = "com.3";
    public static final String COMMENT4 = "com.4";
    public static final String COMMENT5 = "com.5";
    public static final String COMMENT_VALUE = "com";
    public static final String COMMENT_LOG_POINT = "comlgpt";
    public static final String COMMENT_OPERATION = "comopn";

    // ============================================
    // Transaction Fields
    // ============================================
    public static final String TRANSACTION_TYPE = "type";
    public static final String TRANSACTION_NUMBER = "xnum";

    // ============================================
    // Decision/Loss Information
    // ============================================
    public static final String DECISION_ID = "decisionid";
    public static final String DECISION_DATE = "decisiondt";
    public static final String LOSS_ID = "lossid";
    public static final String LOSS_REVISION = "lossrev";
    public static final String LOSS_DATE = "lossdt";

    // ============================================
    // Revision Fields
    // ============================================
    public static final String REVISION = "rev";
    public static final String REVISION_FULL = "revision";
    public static final String EC_NUMBER = "ecnumber";

    // ============================================
    // Manufacturing Fields
    // ============================================
    public static final String MANUFACTURING_REASON = "mreason";
    public static final String PHOTO = "photo";

    // ============================================
    // SMS Response Fields
    // ============================================
    public static final String SMS_CODE = "smscode";
    public static final String SMS_ERROR = "smserr";
    public static final String REPLY = "reply";
    public static final String COMMAND = "command";

    // ============================================
    // SMF05 Request Types
    // ============================================
    public static final String SMF05_REQUEST_DISPLAY = "DIS";
    public static final String SMF05_REQUEST_COPY = "CPY";
    public static final String SMF05_REQUEST_CHANGE = "CHG";
    public static final String SMF05_REQUEST_OBSOLETE = "OBS";
    public static final String SMF05_REQUEST_LIST = "LST";
    public static final String SMF05_REQUEST_LIST_OBSOLETE = "LSO";
    public static final String SMF05_FIND_ACTIVE_YES = "Y";
    public static final String SMF05_FIND_ACTIVE_NO = "N";
    public static final String FIND_ACTIVE = "findactive";

    // ============================================
    // Copy Operation Fields
    // ============================================
    public static final String COPY_FACTORY = "copyfac";
    public static final String COPY_DEVICE = "copydev";
    public static final String COPY_REVISION = "copyrev";
    public static final String COPY_PLAN = "copypln";
    public static final String COPY_FINAL = "copyfin";

}
