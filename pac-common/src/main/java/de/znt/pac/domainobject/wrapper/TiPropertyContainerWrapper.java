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

import de.znt.ZModels.ZListModel;
import de.znt.ZModels.ZModel;
import de.znt.ZModels.ZModelTypes;
import de.znt.ZTypes.*;
import de.znt.oistarter.logging.Log;
import de.znt.oistarter.logging.LogFactory;
import de.znt.pac.util.TiUtils;
import de.znt.util.PropertyHelper;
import de.znt.util.exception.InvalidNameException;
import de.znt.util.exception.InvalidTypeException;
import de.znt.util.exception.InvalidValueException;
import de.znt.zutil.container.PropertyContainer;
import de.znt.zutil.container.PropertyContainerImpl;
import de.znt.zutil.container.PropertyInspector;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static de.znt.zutil.container.PropertyContainerUtil.SEPARATOR_CHAR;

public class TiPropertyContainerWrapper
{
    private static Log _logger = LogFactory.getLog(TiPropertyContainerWrapper.class);

    protected static final String INSPECT_DATE_AS_LONG_PROPERTY = "PropertyContainerImpl.InspectDateAsLong";

    final PropertyContainer _container;

    public TiPropertyContainerWrapper(PropertyContainer container)
    {
        _container = container;
    }

    int getInt(String key, int index)
    {
        return _container.getInteger(key + PropertyContainer.SEPARATOR + PropertyContainer.INDEX + index, null);
    }

    int getInt(int index)
    {
        return _container.getInteger(PropertyContainer.INDEX + index, null);
    }

    /**
     * Used when need to access a complex property container structure, ie: a property container within another property container
     */

    List<String> getStringArray(String... key)
    {
        final List<String> result = new ArrayList<>();
        Pattern pattern = Pattern.compile(key[0]);
        for (String entry : _container.keySet())
        {
            if (!pattern.matcher(entry).matches())
                continue;
            try
            {
                PropertyContainer subContainer = _container.getPropertyContainer(entry);
                ArrayList<Object> raw = new ArrayList<>();
                extractValue(raw, subContainer, key);
                result.addAll(convertToStringArray(raw));
            }
            catch (ClassCastException | InvalidTypeException e)
            {
                // Value at this key is a ZStringArray, not a sub-container — extract directly
                if (_container instanceof PropertyContainerImpl)
                {
                    ZListModel<ZModel> backingList = ((PropertyContainerImpl) _container).getListModel();
                    for (int i = 0; i < backingList.getElementCount(); i++)
                    {
                        ZModel model = backingList.getElementAt(i);
                        if (model instanceof ZStringArray && entry.equals(model.getZIdentifier().getZID()))
                        {
                            for (String s : ((ZStringArray) model).getStringArray())
                                result.add(s);
                            break;
                        }
                    }
                }
            }
        }
        return result;
    }

    List<Integer> getIntegerArray(String... key)
    {
        final List<Integer> result = new ArrayList<>();
        Pattern pattern = Pattern.compile(key[0]);
        for (String entry : _container.keySet())
        {
            if (!pattern.matcher(entry).matches())
                continue;
            try
            {
                PropertyContainer subContainer = _container.getPropertyContainer(entry);
                ArrayList<Object> raw = new ArrayList<>();
                extractValue(raw, subContainer, key);
                result.addAll(convertToIntArray(raw));
            }
            catch (ClassCastException | InvalidTypeException e)
            {
                // Value at this key is a ZIntegerArray, not a sub-container — extract directly
                if (_container instanceof PropertyContainerImpl)
                {
                    ZListModel<ZModel> backingList = ((PropertyContainerImpl) _container).getListModel();
                    for (int i = 0; i < backingList.getElementCount(); i++)
                    {
                        ZModel model = backingList.getElementAt(i);
                        if (model instanceof ZIntegerArray && entry.equals(model.getZIdentifier().getZID()))
                        {
                            for (int v : ((ZIntegerArray) model).getIntArray())
                                result.add(v);
                            break;
                        }
                    }
                }
            }
        }
        return result;
    }

    List<Float> getFloatArray(String key)
    {
        final List<Float> result = new ArrayList<>();
        Pattern pattern = Pattern.compile(key);
        for (String entry : _container.keySet())
        {
            if (!pattern.matcher(entry).matches())
                continue;
            try
            {
                PropertyContainer subContainer = _container.getPropertyContainer(entry);
                ArrayList<Object> raw = new ArrayList<>();
                extractValue(raw, subContainer, entry);
                result.addAll(convertToFloatArray(raw));
            }
            catch (ClassCastException | InvalidTypeException e)
            {
                // Value at this key is a ZFloatArray, not a sub-container — extract directly
                if (_container instanceof PropertyContainerImpl)
                {
                    ZListModel<ZModel> backingList = ((PropertyContainerImpl) _container).getListModel();
                    for (int i = 0; i < backingList.getElementCount(); i++)
                    {
                        ZModel model = backingList.getElementAt(i);
                        if (model instanceof ZFloatArray && entry.equals(model.getZIdentifier().getZID()))
                        {
                            for (float f : ((ZFloatArray) model).getFloatArray())
                                result.add(f);
                            break;
                        }
                    }
                }
            }
        }
        return result;
    }

    List<Boolean> getBooleanArray(String... key)
    {
        final List<Boolean> result = new ArrayList<>();
        Pattern pattern = Pattern.compile(key[0]);
        for (String entry : _container.keySet())
        {
            if (!pattern.matcher(entry).matches())
                continue;
            try
            {
                PropertyContainer subContainer = _container.getPropertyContainer(entry);
                ArrayList<Object> raw = new ArrayList<>();
                extractValue(raw, subContainer, key);
                result.addAll(convertToBooleanArray(raw));
            }
            catch (ClassCastException | InvalidTypeException e)
            {
                // Value at this key is a ZBooleanArray, not a sub-container — extract directly
                if (_container instanceof PropertyContainerImpl)
                {
                    ZListModel<ZModel> backingList = ((PropertyContainerImpl) _container).getListModel();
                    for (int i = 0; i < backingList.getElementCount(); i++)
                    {
                        ZModel model = backingList.getElementAt(i);
                        if (model instanceof ZBooleanArray && entry.equals(model.getZIdentifier().getZID()))
                        {
                            for (boolean b : ((ZBooleanArray) model).getBooleanArray())
                                result.add(b);
                            break;
                        }
                    }
                }
            }
        }
        return result;
    }

    List<Double> getDoubleArray(String... key)
    {
        final List<Double> result = new ArrayList<>();
        Pattern pattern = Pattern.compile(key[0]);
        for (String entry : _container.keySet())
        {
            if (!pattern.matcher(entry).matches())
                continue;
            try
            {
                PropertyContainer subContainer = _container.getPropertyContainer(entry);
                ArrayList<Object> raw = new ArrayList<>();
                extractValue(raw, subContainer, key);
                result.addAll(convertToDoubleArray(raw));
            }
            catch (ClassCastException | InvalidTypeException e)
            {
                // Value at this key is a ZDoubleArray, not a sub-container — extract directly
                if (_container instanceof PropertyContainerImpl)
                {
                    ZListModel<ZModel> backingList = ((PropertyContainerImpl) _container).getListModel();
                    for (int i = 0; i < backingList.getElementCount(); i++)
                    {
                        ZModel model = backingList.getElementAt(i);
                        if (model instanceof ZDoubleArray && entry.equals(model.getZIdentifier().getZID()))
                        {
                            for (double v : ((ZDoubleArray) model).getDoubleArray())
                                result.add(v);
                            break;
                        }
                    }
                }
            }
        }
        return result;
    }

    List<Long> getLongArray(String... key)
    {
        final List<Long> result = new ArrayList<>();
        Pattern pattern = Pattern.compile(key[0]);
        for (String entry : _container.keySet())
        {
            if (!pattern.matcher(entry).matches())
                continue;
            try
            {
                PropertyContainer subContainer = _container.getPropertyContainer(entry);
                ArrayList<Object> raw = new ArrayList<>();
                extractValue(raw, subContainer, key);
                result.addAll(convertToLongArray(raw));
            }
            catch (ClassCastException | InvalidTypeException e)
            {
                // Value at this key is a ZLongArray, not a sub-container — extract directly
                if (_container instanceof PropertyContainerImpl)
                {
                    ZListModel<ZModel> backingList = ((PropertyContainerImpl) _container).getListModel();
                    for (int i = 0; i < backingList.getElementCount(); i++)
                    {
                        ZModel model = backingList.getElementAt(i);
                        if (model instanceof ZLongArray && entry.equals(model.getZIdentifier().getZID()))
                        {
                            for (long v : ((ZLongArray) model).getLongArray())
                                result.add(v);
                            break;
                        }
                    }
                }
            }
        }
        return result;
    }

    List<Short> getShortArray(String... key)
    {
        final List<Short> result = new ArrayList<>();
        Pattern pattern = Pattern.compile(key[0]);
        for (String entry : _container.keySet())
        {
            if (!pattern.matcher(entry).matches())
                continue;
            try
            {
                PropertyContainer subContainer = _container.getPropertyContainer(entry);
                ArrayList<Object> raw = new ArrayList<>();
                extractValue(raw, subContainer, key);
                result.addAll(convertToShortArray(raw));
            }
            catch (ClassCastException | InvalidTypeException e)
            {
                // Value at this key is a ZShortArray, not a sub-container — extract directly
                if (_container instanceof PropertyContainerImpl)
                {
                    ZListModel<ZModel> backingList = ((PropertyContainerImpl) _container).getListModel();
                    for (int i = 0; i < backingList.getElementCount(); i++)
                    {
                        ZModel model = backingList.getElementAt(i);
                        if (model instanceof ZShortArray && entry.equals(model.getZIdentifier().getZID()))
                        {
                            for (short v : ((ZShortArray) model).getShortArray())
                                result.add(v);
                            break;
                        }
                    }
                }
            }
        }
        return result;
    }

    List<Byte> getByteArray(String... key)
    {
        final List<Byte> result = new ArrayList<>();
        Pattern pattern = Pattern.compile(key[0]);
        for (String entry : _container.keySet())
        {
            if (!pattern.matcher(entry).matches())
                continue;
            try
            {
                PropertyContainer subContainer = _container.getPropertyContainer(entry);
                ArrayList<Object> raw = new ArrayList<>();
                extractValue(raw, subContainer, key);
                result.addAll(convertToByteArray(raw));
            }
            catch (ClassCastException | InvalidTypeException e)
            {
                // Value at this key is a ZByteArray, not a sub-container — extract directly
                if (_container instanceof PropertyContainerImpl)
                {
                    ZListModel<ZModel> backingList = ((PropertyContainerImpl) _container).getListModel();
                    for (int i = 0; i < backingList.getElementCount(); i++)
                    {
                        ZModel model = backingList.getElementAt(i);
                        if (model instanceof ZByteArray && entry.equals(model.getZIdentifier().getZID()))
                        {
                            for (byte v : ((ZByteArray) model).getByteArray())
                                result.add(v);
                            break;
                        }
                    }
                }
            }
        }
        return result;
    }

    private void extractValue(ArrayList<Object> values, PropertyContainer subContainer, String... propertyNameRegExpression)
    {
        if (subContainer != null)
        {
            try
            {
                PropertyInspector inspector = new PropertyInspector()
                {
                    @Override
                    public void inspect(String name, Object value, int index)
                    {
                        if (propertyNameRegExpression.length > 1)
                        {
                            String regExpression = propertyNameRegExpression[1];
                            Pattern pattern = Pattern.compile(regExpression);
                            Matcher matcher = pattern.matcher(name);
                            boolean matches = matcher.matches();
                            _logger.debug("Matching name '" + name + "' with regex '" + regExpression + "', result = " + matches);
                            if (matches)
                            {
                                values.add(value);
                            }
                        }
                        else
                        {
                            values.add(value);
                        }
                    }
                };
                subContainer.inspectProperties(inspector);
            }
            catch (Exception e)
            {
                Throwable rootCause = TiUtils.getExceptionRootCause(e);
                _logger.error(rootCause.getMessage());
            }

            /*if (values == null || values.size() == 0)
            {
                PropertyInspector inspector = new PropertyInspector()
                {
                    @Override
                    public void inspect(String name, Object value, int index)
                    {
                        values.add(value);
                    }
                };

                ZListModel<ZModel> list = ((PropertyContainerImpl) subContainer).getListModel();
                int elementCount = list.getElementCount();
                for (int index = 0; index < elementCount; index++)
                {
                    ZModel model = list.getElementAt(index);
                    inspectProperty(inspector, model, null, index, key);
                }
            }*/
        }
    }

    private void inspectProperty(PropertyInspector inspector, ZModel model, String parentName, int index, String key)
            throws InvalidTypeException, InvalidValueException, InvalidNameException
    {
        String name = key;
        name = createModelPath(parentName, name);

        byte modelType = model.getModelType();
        switch (modelType)
        {
            case ZModelTypes.zBoolean:
                inspector.inspect(name, ((ZBoolean) model).getBooleanValue(), index);
                break;
            case ZModelTypes.zBooleanArray:
                inspector.inspect(name, ((ZBooleanArray) model).getBooleanArray(), index);
                break;
            case ZModelTypes.zByte:
                inspector.inspect(name, ((ZByte) model).getByteValue(), index);
                break;
            case ZModelTypes.zByteArray:
                inspector.inspect(name, ((ZByteArray) model).getByteArray(), index);
                break;
            case ZModelTypes.zChar:
                inspector.inspect(name, ((ZChar) model).getCharValue(), index);
                break;
            case ZModelTypes.zDouble:
                inspector.inspect(name, ((ZDouble) model).getDoubleValue(), index);
                break;
            case ZModelTypes.zDoubleArray:
                inspector.inspect(name, ((ZDoubleArray) model).getDoubleArray(), index);
                break;
            case ZModelTypes.zFloat:
                inspector.inspect(name, ((ZFloat) model).getFloatValue(), index);
                break;
            case ZModelTypes.zFloatArray:
                inspector.inspect(name, ((ZFloatArray) model).getFloatArray(), index);
                break;
            case ZModelTypes.zInteger:
                inspector.inspect(name, ((ZInteger) model).getIntValue(), index);
                break;
            case ZModelTypes.zIntegerArray:
                inspector.inspect(name, ((ZIntegerArray) model).getIntArray(), index);
                break;
            case ZModelTypes.zLong:
                inspector.inspect(name, ((ZLong) model).getLongValue(), index);
                break;
            case ZModelTypes.zLongArray:
                inspector.inspect(name, ((ZLongArray) model).getLongArray(), index);
                break;
            case ZModelTypes.zShort:
                inspector.inspect(name, ((ZShort) model).getShortValue(), index);
                break;
            case ZModelTypes.zShortArray:
                inspector.inspect(name, ((ZShortArray) model).getShortArray(), index);
                break;
            case ZModelTypes.zString:
                inspector.inspect(name, ((ZString) model).getStringValue(), index);
                break;
            case ZModelTypes.zStringArray:
                inspector.inspect(name, ((ZStringArray) model).getStringArray(), index);
                break;
            case ZModelTypes.zDate:
                long dateInMillis = ((ZDate) model).getTime();
                boolean inspectDateAsLong = Boolean.parseBoolean(PropertyHelper.getProperty(INSPECT_DATE_AS_LONG_PROPERTY, "true"));
                Object date = inspectDateAsLong ? dateInMillis : new Date(dateInMillis);
                inspector.inspect(name, date, index);
                break;
            case ZModelTypes.zList:
            case ZModelTypes.zKeyedList:
                inspectPropertyList(inspector, parentName, ((ZListModel<?>) model));
                break;
            default:
                throw new InvalidTypeException("Type of parameter value not handled: " + model.getClass() + ".");
        }
    }

    private void inspectPropertyList(PropertyInspector inspector, String parentName, ZListModel<?> list)
            throws InvalidTypeException, InvalidValueException, InvalidNameException
    {
        int size = list.getElementCount();

        String myName = list.getZIdentifier().getZID();
        myName = createModelPath(parentName, myName);
        for (int index = 0; index < size; index++)
        {
            ZModel subElement = list.getElementAt(index);
            inspectProperty(inspector, subElement, myName, index, "");
        }
    }

    private String createModelPath(String parentName, String name)
    {
        if (parentName != null && !parentName.isEmpty())
        {
            name = parentName + SEPARATOR_CHAR + name;
        }
        return name;
    }

    /**
     * Generic method to convert a List of Objects to a List of a specific type.
     *
     * @param objectList List of objects to convert
     * @param mapper     Function to map an Object to the desired type
     * @param <T>        Desired type
     * @return List of converted type
     */
    private <T> List<T> convertList(List<Object> objectList, Function<Object, T> mapper)
    {
        List<T> resultList = new ArrayList<>(objectList.size());

        for (Object obj : objectList)
        {
            resultList.add(mapper.apply(obj));
        }

        return resultList;
    }

    private List<Float> convertFloatList(List<Object> objectList)
    {
        List<Float> resultList = new ArrayList<>(objectList.size());

        for (Object obj : objectList)
        {
            resultList.add(Float.valueOf(obj.toString()));
        }

        return resultList;
    }

    /**
     * Convert List of Objects to List of Integers.
     *
     * @param objectList List of objects to convert
     * @return List of Integers
     */
    private List<Integer> convertToIntArray(List<Object> objectList)
    {
        return convertList(objectList, obj -> {
            if (obj instanceof Integer)
            {
                return (Integer) obj;
            }
            else if (obj instanceof Long)
            {
                return ((Long) obj).intValue();
            }
            else if (obj instanceof Short)
            {
                return ((Short) obj).intValue();
            }
            else
            {
                throw new IllegalArgumentException("List contains non-Integer elements");
            }
        });
    }

    private List<Float> convertToFloatArray(List<Object> objectList)
    {
        return convertFloatList(objectList);
    }

    private List<String> convertToStringArray(List<Object> objectList)
    {
        return convertList(objectList, obj -> {
            if (obj instanceof String)
            {
                return (String) obj;
            }
            else
            {
                throw new IllegalArgumentException("List contains non-String elements");
            }
        });
    }

    /**
     * Convert List of Objects to List of Booleans.
     *
     * @param objectList List of objects to convert
     * @return List of Booleans
     */
    private List<Boolean> convertToBooleanArray(List<Object> objectList)
    {
        return convertList(objectList, obj -> {
            if (obj instanceof Boolean)
            {
                return (Boolean) obj;
            }
            else
            {
                throw new IllegalArgumentException("List contains non-Boolean elements");
            }
        });
    }

    private List<Double> convertToDoubleArray(List<Object> objectList)
    {
        return convertList(objectList, obj -> {
            if (obj instanceof Double)
            {
                return (Double) obj;
            }
            else if (obj instanceof Float)
            {
                return ((Float) obj).doubleValue();
            }
            else if (obj instanceof Long)
            {
                return ((Long) obj).doubleValue();
            }
            else if (obj instanceof Integer)
            {
                return ((Integer) obj).doubleValue();
            }
            else
            {
                throw new IllegalArgumentException("List contains non-Double elements");
            }
        });
    }

    private List<Long> convertToLongArray(List<Object> objectList)
    {
        return convertList(objectList, obj -> {
            if (obj instanceof Long)
            {
                return (Long) obj;
            }
            else if (obj instanceof Integer)
            {
                return ((Integer) obj).longValue();
            }
            else if (obj instanceof Short)
            {
                return ((Short) obj).longValue();
            }
            else
            {
                throw new IllegalArgumentException("List contains non-Long elements");
            }
        });
    }

    private List<Short> convertToShortArray(List<Object> objectList)
    {
        return convertList(objectList, obj -> {
            if (obj instanceof Short)
            {
                return (Short) obj;
            }
            else if (obj instanceof Integer)
            {
                return ((Integer) obj).shortValue();
            }
            else
            {
                throw new IllegalArgumentException("List contains non-Short elements");
            }
        });
    }

    private List<Byte> convertToByteArray(List<Object> objectList)
    {
        return convertList(objectList, obj -> {
            if (obj instanceof Byte)
            {
                return (Byte) obj;
            }
            else if (obj instanceof Integer)
            {
                return ((Integer) obj).byteValue();
            }
            else
            {
                throw new IllegalArgumentException("List contains non-Byte elements");
            }
        });
    }

    public List<List<Object>> getGroupedRawDataList(String... propertyNameRegExpressions)
    {
        List<List<Object>> groupedValues = new ArrayList<>();
        Pattern topLevelPattern = Pattern.compile(propertyNameRegExpressions[0]);

        for (String key : _container.keySet())
        {
            Matcher topMatcher = topLevelPattern.matcher(key);
            if (topMatcher.matches())
            {
                PropertyContainer subContainer = _container.getPropertyContainer(key);
                if (subContainer instanceof PropertyContainerImpl)
                {
                    ZListModel<ZModel> list = ((PropertyContainerImpl) subContainer).getListModel();
                    int count = list.getElementCount();
                    for (int i = 0; i < count; i++)
                    {
                        ZModel model = list.getElementAt(i);
                        if (model instanceof ZListModel)
                        {
                            final ArrayList<Object> values = new ArrayList<>();

                            PropertyContainerImpl childSubContainer = new PropertyContainerImpl((ZListModel<ZModel>) model);
                            extractValue(values, childSubContainer, propertyNameRegExpressions);
                            //                        extractValuesFromModel(group, model, propertyNameRegExpressions);
//                            if (!values.isEmpty())
//                            {
                            groupedValues.add(values);
//                            }
                        }
                    }
                }
            }
        }

        return groupedValues;
    }

    private void extractValuesFromModel(List<Object> group, ZModel model, String... propertyNameRegExpressions)
    {
        try
        {
            PropertyInspector inspector = new PropertyInspector()
            {
                @Override
                public void inspect(String name, Object value, int index)
                {
                    if (propertyNameRegExpressions.length > 1)
                    {
                        Pattern pattern = Pattern.compile(propertyNameRegExpressions[1]);
                        if (pattern.matcher(name).matches())
                        {
                            group.add(value);
                        }
                    }
                    else
                    {
                        group.add(value);
                    }
                }
            };

            inspectProperty(inspector, model, null, -1, propertyNameRegExpressions[1]);
        }
        catch (Exception e)
        {
            _logger.error("Failed to extract model values: " + TiUtils.getExceptionRootCause(e).getMessage());
        }
    }

}
