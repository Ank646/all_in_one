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

package de.znt.pac.domainobject.wrapper;

import de.znt.oistarter.logging.Log;
import de.znt.oistarter.logging.LogFactory;
import de.znt.pac.ItemNotFoundException;
import de.znt.pac.deo.triggerprovider.secs.SecsAlarm;
import de.znt.pac.deo.triggerprovider.secs.SecsReport;
import de.znt.pac.domainobject.event.EquipmentEvent;
import de.znt.pac.domainobject.event.EquipmentReport;

import java.util.List;

import static de.znt.pac.TiEquipmentConstant.SV_PROCESS_STATE_CURRENT;
import static de.znt.pac.TiEquipmentConstant.SV_PROCESS_STATE_PREVIOUS;

public class TiEquipmentEventWrapper
{
    private        EquipmentEvent _equipmentEvent;
    private static Log            _logger = LogFactory.getLog(TiEquipmentEventWrapper.class);

    public static final String IS_SET         = "IsSet";
    public static final String ALARM_ID       = "AlarmId";
    public static final String ALARM_TEXT     = "AlarmText";
    public static final String ALARM_BASETIME = "BaseTime";
    public static final String ALARM_NAME     = "AlarmName";
    public static final String ALARM_CODE     = "AlarmCode";

    public TiEquipmentEventWrapper(EquipmentEvent equipmentEvent)
    {
        _equipmentEvent = equipmentEvent;
    }

    private void setStringProperty(String key, String value)
    {
        if (value == null)
        {
            _logger.warn("WARNING: [" + _equipmentEvent.getId() + "]: Set string property key '" + key + "' value is null");
            value = "";
        }
        else
        {
            _logger.info("[" + _equipmentEvent.getId() + "]: Set string property key '" + key + "' value to '" + value + "'");
        }
        _equipmentEvent.getPropertyContainer().setString(key, value);
    }

    private String getStringProperty(String key, String defaultValue)
    {
        return _equipmentEvent.getPropertyContainer().getString(key, defaultValue);
    }

    private void setBooleanProperty(String key, boolean value)
    {
        _logger.info("[" + _equipmentEvent.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _equipmentEvent.getPropertyContainer().setBoolean(key, value);
    }

    private boolean getBooleanProperty(String key, boolean defaultValue)
    {
        return _equipmentEvent.getPropertyContainer().getBoolean(key, defaultValue);
    }

    private void setIntegerProperty(String key, int value)
    {
        _logger.info("[" + _equipmentEvent.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _equipmentEvent.getPropertyContainer().setInteger(key, value);
    }

    private int getIntegerProperty(String key, int defaultValue)
    {
        return _equipmentEvent.getPropertyContainer().getInteger(key, defaultValue);
    }

    private void setLongProperty(String key, long value)
    {
        _logger.info("[" + _equipmentEvent.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _equipmentEvent.getPropertyContainer().setLong(key, value);
    }

    private Long getLongProperty(String key, Long defaultValue)
    {
        return _equipmentEvent.getPropertyContainer().getLong(key, defaultValue);
    }

    /**
     * Set SecsAlarm information to EquipmentEvent
     * i:e
     * <li> IsSet </li>
     * <li> AlarmId </li>
     * <li> AlarmText </li>
     *
     * @param secsAlarm
     */
    public void setAlarmInfo(SecsAlarm secsAlarm)
    {
        setBooleanProperty(IS_SET, secsAlarm.isSet());
        setIntegerProperty(ALARM_ID, secsAlarm.getId());
        setStringProperty(ALARM_TEXT, secsAlarm.getText());
        setLongProperty(ALARM_BASETIME, secsAlarm.getTime().toInstant().getEpochSecond());
        setStringProperty(ALARM_NAME, secsAlarm.getName());

        byte code = secsAlarm.getCode();
        long longValue = code & 0xFF;
        setLongProperty(ALARM_CODE, longValue);
    }

    public boolean isSet()
    {
        return getBooleanProperty(IS_SET, false);
    }

    public int getAlarmId()
    {
        return getIntegerProperty(ALARM_ID, -1);
    }

    public String getAlarmText()
    {
        return getStringProperty(ALARM_TEXT, "Not-Def");
    }

    public Long getAlarmBaseTime()
    {
        return getLongProperty(ALARM_BASETIME, null);
    }

    public String getAlarmName()
    {
        return getStringProperty(ALARM_NAME, "Not-Def");
    }

    public Long getAlarmCode()
    {
        return getLongProperty(ALARM_CODE, 0L);
    }

    /**
     * @return Evaluated previous process state from equipmentEvent data
     * @throws ItemNotFoundException
     */
    public int getPreviousProcessState()
    {
        try
        {
            Number valueFromAssignedReports = _equipmentEvent.getNumberValueFromAssignedReports(SV_PROCESS_STATE_PREVIOUS);
            return valueFromAssignedReports.intValue();
        }
        catch (ItemNotFoundException e)
        {
            return -1;
        }
    }

    /**
     * @return Evaluated current process state from equipmentEvent data
     * @throws ItemNotFoundException
     */
    public int getCurrentProcessState()
            throws ItemNotFoundException
    {
        try
        {
            Number valueFromAssignedReports = _equipmentEvent.getNumberValueFromAssignedReports(SV_PROCESS_STATE_CURRENT);
            return valueFromAssignedReports.intValue();
        }
        catch (ItemNotFoundException e)
        {
            return -1;
        }
    }

    /**
     * Get String[] from secsEvent report
     *
     * @param reportName
     * @param parameterName
     * @return String[]
     */
    public String[] getStringArrayFromSecsEventReportByReportName(String reportName, String parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        SecsReport report = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            if (equipmentReport.getName().equals(reportName))
            {
                TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
                String[] stringArray = tiPropertyContainerWrapper.getStringArray(parameterName).toArray(new String[0]);
                return stringArray;
            }
        }

        return null;
    }

    /**
     * Get Integer[] from secsEvent report
     *
     * @param reportName
     * @param parameterName
     * @return Integer[]
     */
    public Integer[] getIntegerArrayFromSecsEventReportByReportName(String reportName, String parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        SecsReport report = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            if (equipmentReport.getName().equals(reportName))
            {
                TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
                Integer[] integerArray = tiPropertyContainerWrapper.getIntegerArray(parameterName).toArray(new Integer[0]);
                return integerArray;
            }
        }

        return new Integer[0];
    }

    public String[] getStringArrayFromSecsEventReport(String... parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        SecsReport report = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
            String[] stringArray = tiPropertyContainerWrapper.getStringArray(parameterName).toArray(new String[0]);
            return stringArray;
        }

        return null;
    }

    public Boolean[] getBooleanArrayFromSecsEventReport(String... parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        SecsReport report = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
            Boolean[] stringArray = tiPropertyContainerWrapper.getBooleanArray(parameterName).toArray(new Boolean[0]);
            return stringArray;
        }

        return null;
    }

    public Integer[] getIntegerArrayFromSecsEventReport(String... parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        SecsReport report = null;
        Integer[] intArray = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
            Integer[] tempIntArray = tiPropertyContainerWrapper.getIntegerArray(parameterName).toArray(new Integer[0]);
            if (tempIntArray != null && tempIntArray.length > 0)
            {
                intArray = tempIntArray;
            }
        }

        return intArray;
    }

    public Double[] getDoubleArrayFromSecsEventReport(String... parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        Double[] doubleArray = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
            Double[] tempDoubleArray = tiPropertyContainerWrapper.getDoubleArray(parameterName).toArray(new Double[0]);
            if (tempDoubleArray != null && tempDoubleArray.length > 0)
            {
                doubleArray = tempDoubleArray;
            }
        }

        return doubleArray;
    }

    public Long[] getLongArrayFromSecsEventReport(String... parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        Long[] longArray = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
            Long[] tempLongArray = tiPropertyContainerWrapper.getLongArray(parameterName).toArray(new Long[0]);
            if (tempLongArray != null && tempLongArray.length > 0)
            {
                longArray = tempLongArray;
            }
        }

        return longArray;
    }

    public Short[] getShortArrayFromSecsEventReport(String... parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        Short[] shortArray = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
            Short[] tempShortArray = tiPropertyContainerWrapper.getShortArray(parameterName).toArray(new Short[0]);
            if (tempShortArray != null && tempShortArray.length > 0)
            {
                shortArray = tempShortArray;
            }
        }

        return shortArray;
    }

    public Byte[] getByteArrayFromSecsEventReport(String... parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        Byte[] byteArray = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
            Byte[] tempByteArray = tiPropertyContainerWrapper.getByteArray(parameterName).toArray(new Byte[0]);
            if (tempByteArray != null && tempByteArray.length > 0)
            {
                byteArray = tempByteArray;
            }
        }

        return byteArray;
    }

    public Float[] getFloatArrayFromSecsEventReport(String parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        SecsReport report = null;
        Float[] floatArray = null;
        for (EquipmentReport equipmentReport : assignedReports)
        {
            TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
            Float[] tempFloatArray = tiPropertyContainerWrapper.getFloatArray(parameterName).toArray(new Float[0]);
            if (tempFloatArray != null && tempFloatArray.length > 0)
            {
                floatArray = tempFloatArray;
            }
        }

        return floatArray;
    }

    public List getGroupedArrayFromSecsEventReport(String... parameterName)
    {
        List<EquipmentReport> assignedReports = _equipmentEvent.getEquipmentReports();
        for (EquipmentReport equipmentReport : assignedReports)
        {
            TiPropertyContainerWrapper tiPropertyContainerWrapper = new TiPropertyContainerWrapper(equipmentReport.getPropertyContainer());
            List<List<Object>> groupedRawDataList = tiPropertyContainerWrapper.getGroupedRawDataList(parameterName);
            if (groupedRawDataList != null && groupedRawDataList.size() > 0)
            {
                return groupedRawDataList;
            }
        }

        return null;
    }
}
