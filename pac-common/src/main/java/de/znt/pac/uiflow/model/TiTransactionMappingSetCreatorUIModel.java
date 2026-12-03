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

package de.znt.pac.uiflow.model;

import com.vaadin.flow.data.provider.hierarchy.TreeData;
import com.vaadin.flow.data.provider.hierarchy.TreeDataProvider;
import de.znt.pac.mapping.data.*;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.TiViewUtils;
import de.znt.util.error.ErrorManager;

import java.util.*;

public class TiTransactionMappingSetCreatorUIModel
    extends TiUIModel
{

    public static final  String SCHEMA_TI_MAPPING_SET                      = "TiMappingSet";
    private static final String SCHEMA_TI_MAPPING                          = "TiMapping";
    public static final  String SCHEMA_COMPONENT_DEFAULT_MAPPING           = "DefaultMapping";
    public static final  String CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR = ".";

    public TiTransactionMappingSetCreatorUIModel()
    {
    }

    public SchemaItem getSchemaItem(SchemaItemRef schemaItemRef)
    {
        List<Schema> schemas = _mappingConfiguration.getSchemas();
        for (Schema schema : schemas)
        {
            for (SchemaComponent schemaComponent : schema.getSchemaComponents())
            {
                for (SchemaItem schemaItem : schemaComponent.getSchemaItems())
                {
                    if (schemaItem.getId().equals(schemaItemRef.getSchemaItemId()))
                    {
                        return schemaItem;
                    }
                }
            }
        }

        return null;
    }

    public SchemaItem getSchemaItem(String schemaItemId)
    {
        List<Schema> schemas = _mappingConfiguration.getSchemas();
        for (Schema schema : schemas)
        {
            for (SchemaComponent schemaComponent : schema.getSchemaComponents())
            {
                for (SchemaItem schemaItem : schemaComponent.getSchemaItems())
                {
                    if (schemaItem.getId().equals(schemaItemId))
                    {
                        return schemaItem;
                    }
                }
            }
        }

        return null;
    }

    public SchemaItem getRuntimeSchema(String schemaItemId)
    {
        List<Schema> runtimeSchema = getMappingManager().getRuntimeSchemas();
        for (Schema schema : runtimeSchema)
        {
            for (SchemaComponent schemaComponent : schema.getSchemaComponents())
            {
                for (SchemaItem schemaItem : schemaComponent.getSchemaItems())
                {
                    if (schemaItem.getId().equals(schemaItemId))
                    {
                        return schemaItem;
                    }
                }
            }
        }

        return null;
    }

    public void deleteMapping(SchemaComponent value, MappingWrapper mappingWrapper, int size)
    {
        String mappingSetName = value.getName();
        MappingSet mappingSet = getMappingSet(mappingSetName);
        Mapping toBeRemove = null;
        for (Mapping mapping : mappingSet.getMappings())
        {
            if (((MappingWrapper) mapping).getTempId() == (mappingWrapper.getTempId()))
            {
                toBeRemove = mapping;
            }
        }

        if (toBeRemove != null)
        {
            String name = "";
            List<SchemaItemRef> sources = mappingWrapper.getSources();
            if (sources.size() > 0)
            {
                SchemaItemRef schemaItemRef = sources.get(0);
                Schema schema = getMappingManager().getSchema(schemaItemRef);
                SchemaComponent schemaComponent = getMappingManager().getSchemaComponent(schemaItemRef);
                SchemaItem schemaItem = getMappingManager().getSchemaItem(schemaItemRef);

                if (schema != null)
                {
                    String schemaName = schema.getName();
                    String schemaComponentName = schemaComponent.getName();
                    String schemaItemName = schemaItem.getName();
                    name = schemaName + "/" + schemaComponentName + "/" + schemaItemName;
                }
            }

            mappingSet.getMappings().remove(toBeRemove);
            if (size == 1)
            {
                TiViewUtils.showSuccess(PacAllI18n.localize(TiTransactionMappingSetCreatorUIModel.class, "TransactionMappingSetCreator.MappingRemoveSuccessful.Message", name, mappingWrapper.getTempId()));
            }
        }
    }

    public TreeDataProvider<MappingWrapper> getMappings(String mappingSetName)
    {
        TreeData<MappingWrapper> data = new TreeData<MappingWrapper>();
        try
        {
            MappingSet mappingSet = getMappingSet(mappingSetName);
            List<Mapping> mappings = mappingSet.getMappings();
            for (Mapping m : mappings)
            {
                List<SchemaItemRef> sources = m.getSources();
                if (sources.size() == 1)
                {
                    data.addItem(null, (MappingWrapper) m);
                }
                else
                {
                    MappingWrapper rootMapping = new MappingWrapper(((MappingWrapper) m).getTempId());
                    rootMapping.withSources(m.getSources());
                    rootMapping.withTarget(m.getTarget());
                    rootMapping.withConversionId(m.getConversionId());
                    data.addItem(null, rootMapping);

                    for (SchemaItemRef source : sources)
                    {
                        MappingWrapper childMapping = new MappingWrapper();
                        childMapping.withSources(source);
                        childMapping.withTarget(m.getTarget());
                        childMapping.withConversionId(m.getConversionId());

                        try
                        {
                            new Thread();
                            Thread.sleep(10);
                        }
                        catch (InterruptedException e)
                        {
                            e.printStackTrace();
                        }

                        data.addItem(rootMapping, childMapping);
                    }
                }
            }

            TreeDataProvider<MappingWrapper> dataProvider = new TreeDataProvider<MappingWrapper>(data);
            return dataProvider;
        }
        catch (Exception e)
        {
            ErrorManager.handleError(e, this);
        }

        return new TreeDataProvider<MappingWrapper>(new TreeData<MappingWrapper>());
    }

    public MappingWrapper addMapping(MappingSet selectedMappingSet)
    {
        MappingWrapper newMapping = new MappingWrapper();
        newMapping.withSources(new SchemaItemRef());
        newMapping.withTarget(new SchemaItemRef());
        for (MappingSet set : getMappingSet())
        {
            if (set.getName().equals(selectedMappingSet.getName()))
            {
                set.getMappings().add(newMapping);
            }
        }

        try
        {
            new Thread();
            Thread.sleep(10);
        }
        catch (InterruptedException e)
        {
            e.printStackTrace();
        }

        return newMapping;
    }

    public int addMapping(MappingSet mappingSet, List<MappingWrapper> mappingWrapperList)
    {
        mappingSet.withMappings(mappingWrapperList.toArray(new Mapping[mappingWrapperList.size()]));

        return mappingSet.getMappings().size();
    }

    public Collection<Schema> getSchemaSelection()
    {
        List<Schema> runtimeSchemas = getMappingManager().getRuntimeSchemas();
        List<Schema> schemas = _mappingConfiguration.getSchemas();

        List<Schema> completeList = new ArrayList<>();
        completeList.addAll(runtimeSchemas);
        completeList.addAll(schemas);

        return completeList;
    }

    public void saveMapping()
        throws Exception
    {
        List<MappingSet> originalMappingSets = _mappingConfiguration.getMappingSets();
        List<MappingSet> newMappingSets = getMappingSet();
        _mappingConfiguration.getMappingSets().removeAll(originalMappingSets);
        _mappingConfiguration.withMappingSets(newMappingSets);

        getMappingManager().saveMappingConfiguration(_mappingConfiguration);
    }

    public void updateMapping(MappingSet selectedMappingSet, MappingWrapper oldValue, MappingWrapper newValue, String updateItem)
    {
        for (Mapping mapping : selectedMappingSet.getMappings())
        {
            long tempId = ((MappingWrapper) mapping).getTempId();
            if (tempId == oldValue.getTempId())
            {
                switch (updateItem)
                {
                    case "SOURCE":
                        mapping.getSources().removeAll(mapping.getSources());
                        mapping.withSources(newValue.getSources());//refresh model temp object
                        oldValue.getSources().removeAll(oldValue.getSources());
                        oldValue.withSources(mapping.getSources());//refresh UI
                        break;
                    case "TARGET":
                        mapping.setTarget(newValue.getTarget());//refresh model temp object
                        oldValue.setTarget(mapping.getTarget());//refresh UI
                        break;
                    case "CONVERSION":
                        mapping.setConversionId(newValue.getConversionId());//refresh model temp object
                        oldValue.setConversionId(mapping.getConversionId());//refresh UI
                        break;
                    default:
                        break;
                }
            }
        }

        MappingSet toBeRemove = null;
        for (MappingSet mappingSet : _mappingConfiguration.getMappingSets())
        {
            if (mappingSet.getName().equals(selectedMappingSet.getName()))
            {
                toBeRemove = mappingSet;
            }
        }

        if (toBeRemove != null)
        {
            _mappingConfiguration.getMappingSets().remove(toBeRemove);
        }
        _mappingConfiguration.withMappingSets(selectedMappingSet);
    }

    public Conversion getConversion(String conversionId)
    {
        List<Conversion> list = getConversions();
        for (Conversion item : list)
        {
            if (item.getId().equals(conversionId))
            {
                return item;
            }
        }

        return null;
    }

    public List<Conversion> getConversions()
    {
        return _mappingConfiguration.getConversions();
    }

    public Collection<Schema> getTargetSchemaSelection()
    {
        List<Schema> runtimeSchemas = getMappingManager().getRuntimeSchemas();
        List<Schema> schemas = _mappingConfiguration.getSchemas();

        List<Schema> completeList = new ArrayList<>();
        completeList.addAll(runtimeSchemas);
        completeList.addAll(schemas);

        return completeList;
    }

    public void addSchemaItems(MappingSet mappingSet, String schemaId, String schemaComponentId, String destination)
    {
        SchemaItemRef temp = new SchemaItemRef();
        temp.withSchemaId(schemaId);
        temp.withSchemaComponentId(schemaComponentId);

        SchemaComponent schemaComponent = getMappingManager().getSchemaComponent(temp);
        List<Mapping> newMappings = new ArrayList<>();
        if (schemaComponent != null)
        {
            List<SchemaItem> schemaItems = schemaComponent.getSchemaItems();
            for (SchemaItem schemaItem : schemaItems)
            {
                temp = new SchemaItemRef();
                temp.withSchemaId(schemaId);
                temp.withSchemaComponentId(schemaComponentId);

                if (destination.equals("source"))
                {
                    temp.withSourceIndexes(0);
                    temp.withSchemaItemId(schemaItem.getId());
                    if (!fillSourceMapping(mappingSet, temp))
                    {

                        MappingWrapper newMapping = new MappingWrapper();
                        newMapping.withSources(temp);

                        newMappings.add(newMapping);
                    }
                }
                else
                {
                    temp.withSchemaItemId(schemaItem.getId());
                    if (!fillTargetMapping(mappingSet, temp))
                    {

                        MappingWrapper newMapping = new MappingWrapper();
                        newMapping.withTarget(temp);

                        newMappings.add(newMapping);
                    }
                }
            }
        }

        for (Mapping mapping : newMappings)
        {
            String schemaItemId1 = (mapping.getSources() == null) || (mapping.getSources().size() == 0) || (mapping.getSources().get(0).getSchemaItemId() == null) ? "" : mapping.getSources().get(0).getSchemaItemId();
            String schemaItemId = (mapping.getTarget() == null) || (mapping.getTarget().getSchemaItemId() == null) ? "" : mapping.getTarget().getSchemaItemId();
            SchemaItem schemaItem1 = getSchemaItem(schemaItemId1);
            if (schemaItem1 != null)
            {
                schemaItemId1 = schemaItem1.getName();
            }
            SchemaItem schemaItem = getSchemaItem(schemaItemId);
            if (schemaItem != null)
            {
                schemaItemId = schemaItem.getName();
            }
        }

        mappingSet.getMappings().addAll(newMappings);
    }

    boolean fillSourceMapping(MappingSet mappingSet, SchemaItemRef schemaItemRef)
    {
        for (Mapping mapping : mappingSet.getMappings())
        {
            if (mapping.getSources() == null || mapping.getSources().size() == 0)
            {
                mapping.withSources(schemaItemRef);

                return true;
            }
        }

        return false;
    }

    boolean fillTargetMapping(MappingSet mappingSet, SchemaItemRef schemaItemRef)
    {
        for (Mapping mapping : mappingSet.getMappings())
        {
            if (mapping.getTarget() == null)
            {
                mapping.withTarget(schemaItemRef);

                return true;
            }
        }

        return false;
    }

    public void addMappingSet(String value)
    {
        MappingSet newMappingSet = new MappingSet();
        newMappingSet.withName(value);

        getMappingSet().add(newMappingSet);
    }

    public void deleteMappingSet(String mappingSetName)
    {
        Schema schema = getSchema(SCHEMA_TI_MAPPING_SET);

        SchemaComponent toBeRemove = null;
        List<SchemaComponent> schemaComponents = schema.getSchemaComponents();
        for (SchemaComponent schemaComponent : schemaComponents)
        {
            if (schemaComponent.getName().equals(mappingSetName))
            {
                toBeRemove = schemaComponent;
            }
        }

        if (toBeRemove != null)
        {
            schemaComponents.remove(toBeRemove);
        }

        List<MappingSet> mappingSetList = getMappingSet();
        MappingSet mappingSetToBeRemove = null;
        for (MappingSet set : mappingSetList)
        {
            if (set.getName().equals(mappingSetName))
            {
                mappingSetToBeRemove = set;
            }
        }

        if (mappingSetToBeRemove != null)
        {
            mappingSetList.remove(mappingSetToBeRemove);
        }

        if (mappingSetList.size() == 0)
        {
            List<MappingSet> originalMappingSets = _mappingConfiguration.getMappingSets();
            _mappingConfiguration.getMappingSets().removeAll(originalMappingSets);
        }
    }

    public Collection<SchemaComponent> getTiMappingSet()
    {
        Schema schema = getSchema(SCHEMA_TI_MAPPING_SET);
        return schema.getSchemaComponents();
    }

    public SchemaItem getSourceSchemaItem(SchemaComponent schemaComponent)
    {
        return getSchemaItem(schemaComponent, "Source");
    }

    public SchemaItem getTargetSchemaItem(SchemaComponent schemaComponent)
    {
        return getSchemaItem(schemaComponent, "Target");
    }

    @Override
    public SchemaItem getSchemaItem(SchemaComponent schemaComponent, String name)
    {
        List<SchemaItem> schemaItems = schemaComponent.getSchemaItems();
        for (SchemaItem schemaItem : schemaItems)
        {
            if (schemaItem.getName().equals(name))
            {
                return schemaItem;
            }
        }

        return null;
    }

    @Override
    public boolean validateSchema(String schemaName, String schemaComponentName)
    {
        SchemaComponent schemaComponent = getMappingManager().getSchemaComponentByName(schemaName, schemaComponentName);
        return schemaComponent != null;
    }

    public Schema getSchema(SchemaItemRef schemaItemRef)
    {
        List<Schema> schemas = _mappingConfiguration.getSchemas();
        for (Schema schema : schemas)
        {
            if (schema.getId().equals(schemaItemRef.getSchemaId()))
            {
                return schema;
            }
        }

        return null;
    }

    @Override
    public Schema getSchema(String schemaName)
    {
        List<Schema> schemas = _mappingConfiguration.getSchemas();
        for (Schema schema : schemas)
        {
            if (schema.getName().equals(schemaName))
            {
                return schema;
            }
        }

        return null;
    }

    public void addSchemaItem(String schema, String schemaComponent, String schemaItem, SchemaItemType schemaType, String description)
    {
        List<SchemaItem> schemaItems = getSchemaComponent(getSchema(schema), schemaComponent).getSchemaItems();
        SchemaItem newSchemaItem = new SchemaItem(UUID.randomUUID().toString(), schemaItem, description, schemaType, "");
        schemaItems.add(newSchemaItem);
    }

    public SchemaComponent getSchemaComponent(Schema schema, SchemaItemRef schemaItemRef)
    {
        if (schema == null)
        {
            return null;
        }
        List<SchemaComponent> schemaComponents = schema.getSchemaComponents();
        for (SchemaComponent schemaComponent : schemaComponents)
        {
            if (schemaComponent.getId().equals(schemaItemRef.getSchemaComponentId()))
            {
                return schemaComponent;
            }
        }

        return null;
    }

    @Override
    public SchemaComponent getSchemaComponent(Schema schema, String schemaComponentName)
    {
        List<SchemaComponent> schemaComponents = schema.getSchemaComponents();
        for (SchemaComponent schemaComponent : schemaComponents)
        {
            if (schemaComponent.getName().equals(schemaComponentName))
            {
                return schemaComponent;
            }
        }

        return null;
    }

    public void updateConversion(SchemaComponent value, MappingWrapper mappingWrapper)
    {
        String mappingSetName = value.getName();
        MappingSet mappingSet = getMappingSet(mappingSetName);
        List<Mapping> mappings = mappingSet.getMappings();
        for (Mapping mapping : mappings)
        {
            long tempId1 = ((MappingWrapper) mapping).getTempId();
            if (tempId1 == mappingWrapper.getTempId())
            {
                mapping.withConversionId(mappingWrapper.getConversionId());
            }
        }
    }

    public MappingWrapper addMapping(String mappingSetName)
    {
        MappingWrapper newMapping = new MappingWrapper();
        newMapping.withSources(new SchemaItemRef());
        newMapping.withTarget(new SchemaItemRef());
        for (MappingSet set : getMappingSet())
        {
            if (set.getName().equals(mappingSetName))
            {
                set.getMappings().add(newMapping);
            }
        }

        try
        {
            new Thread();
            Thread.sleep(10);
        }
        catch (InterruptedException e)
        {
            e.printStackTrace();
        }

        return newMapping;
    }

    public Schema getDefaultMapping()
    {
        Schema schema = getSchema(SCHEMA_TI_MAPPING);
        return schema;
    }

    public void updateSourceMapping(SchemaComponent value, MappingWrapper mappingWrapper)
    {
        String mappingSetName = value.getName();
        MappingSet mappingSet = getMappingSet(mappingSetName);
        List<Mapping> mappings = mappingSet.getMappings();
        for (Mapping mapping : mappings)
        {
            long tempId1 = ((MappingWrapper) mapping).getTempId();
            if (tempId1 == mappingWrapper.getTempId())
            {
                SchemaItemRef[] newSource = mappingWrapper.getSources().toArray(new SchemaItemRef[mappingWrapper.getSources().size()]);
                List<SchemaItemRef> oldSources = mapping.getSources();
                mapping.getSources().removeAll(oldSources);
                mapping.withSources(Arrays.asList(newSource));
                mapping.withTarget(mappingWrapper.getTarget());
                mapping.withConversionId(mappingWrapper.getConversionId());
            }
        }
    }

    public MappingWrapper getMapping(SchemaComponent value, Long tempId)
    {
        String mappingSetName = value.getName();
        MappingSet mappingSet = getMappingSet(mappingSetName);
        List<Mapping> mappings = mappingSet.getMappings();
        for (Mapping mapping : mappings)
        {
            long tempId1 = ((MappingWrapper) mapping).getTempId();
            if (tempId1 == tempId)
            {
                return (MappingWrapper) mapping;
            }
        }

        return null;
    }
}
