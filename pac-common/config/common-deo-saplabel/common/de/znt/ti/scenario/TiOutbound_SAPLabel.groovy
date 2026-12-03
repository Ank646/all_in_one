package de.znt.ti.scenario


import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.services.sapLabel.operation.schema.LotStc
import de.znt.services.sapLabel.operation.schema.LotStcResponse
import de.znt.services.sapLabel.operation.schema.LotSuffix
import de.znt.services.sapLabel.operation.schema.LotSuffixResponse
import de.znt.services.sapLabel.operation.schema.StcLabel
import de.znt.services.sapLabel.operation.schema.StcLabelResponse

@DeoParameterRegistration(name = TiOutbound_SAPLabel.NAME, type = TiOutbound_SAPLabel.class)
class TiOutbound_SAPLabel
        extends TiOutbound
{
    public static final String NAME                         = "TI-Outbound_SAPLabel"
    public static final String TRIGGER_GETLOTSTC            = "GetLotSTC"
    public static final String TRIGGER_GET_STC_LABEL        = "GetSTCLabel"
    public static final String TRIGGER_GET_LOT_SUFFIX       = "GetLotSuffix"

    public static final String BINDING_LOT_STC              = "LotSTC"
    public static final String BINDING_STC_LABEL            = "STCLabel"
    public static final String BINDING_RESULTS              = "Results"
    public static final String BINDING_LOT_SUFFIX           = "LotSuffix"

    @DeoTrigger(id = TRIGGER_GETLOTSTC, category = CATEGORY_SAPLabel, sortSequence = 1001,
            description = "This DEO trigger should be used to get a list of STC",
            input = [
                    @DeoParameter(id = BINDING_LOT_STC, type = LotStc.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = LotStcResponse.class))
    public LotStcResponse handleGetLotSTC(LotStc lotStc)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_LOT_STC, lotStc)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SAPLabel, TRIGGER_GETLOTSTC, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_STC_LABEL, category = CATEGORY_SAPLabel, sortSequence = 1002,
            description = "This DEO trigger should be used to get a list of labels from STC",
            input = [
                    @DeoParameter(id = BINDING_STC_LABEL, type = StcLabel.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = StcLabelResponse.class))
    public StcLabelResponse handleGetSTCLabel(StcLabel stcLabel)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_STC_LABEL, stcLabel)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SAPLabel, TRIGGER_GET_STC_LABEL, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_LOT_SUFFIX, category = CATEGORY_SAPLabel, sortSequence = 1002,
            description = "This DEO trigger should be used to get the suffix of a lot",
            input = [
                    @DeoParameter(id = BINDING_LOT_SUFFIX, type = LotSuffix.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = LotSuffixResponse.class))
    public LotSuffixResponse handleGetLotSuffix(LotSuffix lotSuffix)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_LOT_SUFFIX, lotSuffix)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SAPLabel, TRIGGER_GET_LOT_SUFFIX, bindingMap)
    }

}
