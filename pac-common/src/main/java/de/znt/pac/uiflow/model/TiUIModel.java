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

import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.data.provider.ListDataProvider;
import de.znt.discretemfg.uiflow.DiscreteMfgUIModel;
import de.znt.mapping.schema.TiMappingUtils;
import de.znt.pac.deo.DeoResourceHandler;
import de.znt.pac.deo.trigger.TriggerProvider;
import de.znt.pac.deo.wiring.DeoWiring;
import de.znt.pac.mapping.data.*;
import de.znt.pac.uiflow.UIModel;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.status.EsaConnectionStatusListComponent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class TiUIModel
    extends DiscreteMfgUIModel
{

    String SCHEMA_TI_MAPPING_SET                      = "TiMappingSet";
    String SCHEMA_ITEM_SOURCE                         = "Source";
    String SCHEMA_ITEM_TARGET                         = "Target";
    String CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR = ".";

    private UIModel[] _uiModelList;

    /*    @Autowired(required = true)
    TransactionManager _transactionManager;*/

    protected MappingConfiguration  _mappingConfiguration = null;
    protected DeoResourceHandler    _deoResourceHandler   = null;
    protected List<TriggerProvider> _triggerProviders;
    public    List<MappingSet>      _tempMappingSets;
    protected boolean               _autoInsertTarget     = false;

    public List<TriggerProvider> getTriggerProviders;

    public TiUIModel()
    {
        setCollapsedNavigation(true);
    }

    public TiUIModel(UIModel[] uiModelList)
    {
        this();
        _uiModelList = uiModelList;
    }

    public UIModel[] getUiModelList()
    {
        return _uiModelList;
    }

    public void setUiModelList(UIModel[] uiModelList)
    {
        this._uiModelList = uiModelList;
    }

    public UIModel getUiModel(Class uiClass)
    {
        for (UIModel uiModel : _uiModelList)
        {
            if (uiModel.getClass().getSimpleName().startsWith(uiClass.getSimpleName()))
            {
                return uiModel;
            }
        }

        return null;
    }

    @Override
    public FlexBoxLayout getPlaceholderContainerComponent()
    {
        EsaConnectionStatusListComponent esaConnectionsAreaLayout = new EsaConnectionStatusListComponent(getConnectionManager());
        FlexBoxLayout layout = new FlexBoxLayout(esaConnectionsAreaLayout);
        layout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        return new FlexBoxLayout(layout);
    }

    public void loadMappingConfiguration()
    {
        try
        {
            _deoResourceHandler = getDeoManager().getDeoResourceHandler().getResourceCopy();
            _mappingConfiguration = getMappingManager().getMappingConfigurationCopy();
            _triggerProviders = getDeoManager().getDeoEventDispatcher().getTriggerProviders();
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    public void clearTempMappingSets()
    {
        _tempMappingSets = new ArrayList<>();
    }

    public void saveMappingConfiguration()
    {
        try
        {
            getMappingManager().saveMappingConfiguration(_mappingConfiguration);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    public void saveDeoResourceHandler()
    {
        try
        {
            getDeoManager().getDeoResourceHandler().save(_deoResourceHandler.getDeoWiringSet(), _deoResourceHandler.getDeoDefinitionSet(), new ArrayList<DeoResourceHandler>());
            _deoResourceHandler = getDeoManager().getDeoResourceHandler().getResourceCopy();
            _deoResourceHandler.reload();
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    protected List<DeoWiring> getDeoWirings()
    {
        return _deoResourceHandler.getDeoWiringSet().getDeoWirings();
    }

    public List<Schema> getSchemas()
    {
        return _mappingConfiguration.getSchemas();
    }

    public boolean addSchema(String schemaName)
    {
        return TiMappingUtils.addSchema(_mappingConfiguration, schemaName);
    }

    public Schema getSchema(String schemaName)
    {
        for (Schema schema : getSchemas())
        {
            if (schema.getName().equalsIgnoreCase(schemaName))
            {
                return schema;
            }
        }
        return new Schema();
    }

    public Schema getSchema(String schemaName, Boolean createIfNull)
    {
        return TiMappingUtils.getSchema(_mappingConfiguration, schemaName, createIfNull);
    }

    public SchemaComponent getSchemaComponent(String schemaName, String schemaComponentName, Boolean createIfNull)
    {
        return TiMappingUtils.getSchemaComponent(_mappingConfiguration, schemaName, schemaComponentName, createIfNull);
    }

    public SchemaComponent getSchemaComponent(Schema schema, String schemaComponentName)
    {
        for (SchemaComponent schemaComponent : schema.getSchemaComponents())
        {
            if (schemaComponent.getName().equalsIgnoreCase(schemaComponentName))
            {
                return schemaComponent;
            }
        }
        return new SchemaComponent();
    }

    public SchemaItem getSchemaItem(String schemaName, String schemaComponentName, String schemaItemName, Boolean createIfNull)
    {
        return TiMappingUtils.getSchemaItem(_mappingConfiguration, schemaName, schemaComponentName, schemaItemName, createIfNull);
    }

    public SchemaItem getSchemaItem(SchemaComponent schemaComponent, String schemaItemName)
    {
        for (SchemaItem schemaItem : schemaComponent.getSchemaItems())
        {
            if (schemaItem.getName().equalsIgnoreCase(schemaItemName))
            {
                return schemaItem;
            }
        }
        return new SchemaItem();
    }

    public SchemaItemGroup getSchemaItemGroup(String schemaName, String schemaItemGroupName)
    {
        for (Schema schema : getSchemas())
        {
            if (schema.getName().equalsIgnoreCase(schemaName))
            {
                for (SchemaItemGroup schemaItemGroup : schema.getSchemaItemGroups())
                {
                    if (schemaItemGroup.getName().equalsIgnoreCase(schemaItemGroupName))
                    {
                        return schemaItemGroup;
                    }
                }
            }
        }
        return new SchemaItemGroup();
    }

    public MappingSet getMappingSet(String mappingSetName)
    {
        for (MappingSet mappingSet : getMappingSet())
        {
            if (mappingSet.getName().equalsIgnoreCase(mappingSetName))
            {
                return mappingSet;
            }
        }
        return null;
    }

    public List<MappingSet> getMappingSet()
    {
        if (_tempMappingSets == null || _tempMappingSets.isEmpty())
        {
            List<MappingSet> mappingSets = _mappingConfiguration.getMappingSets();

            _tempMappingSets = new ArrayList<>();

            for (MappingSet set : mappingSets)
            {
                MappingSet tempMappingSet = new MappingSet();
                tempMappingSet.withName(set.getName());

                for (Mapping mapping : set.getMappings())
                {
                    MappingWrapper tempMapping = new MappingWrapper();
                    tempMapping.withSources(mapping.getSources());
                    tempMapping.withTarget(mapping.getTarget());
                    tempMapping.setConversionId(mapping.getConversionId());

                    tempMappingSet.withMappings(tempMapping);
                    try
                    {
                        new Thread();
                        Thread.sleep(10);
                    }
                    catch (InterruptedException e)
                    {
                        e.printStackTrace();
                    }
                }

                _tempMappingSets.add(tempMappingSet);
            }
        }

        return _tempMappingSets;
    }

    public void addSchemaComponent(String schemaName, SchemaComponent schemaComponent)
    {
        List<SchemaComponent> schemaComponents = getSchema(schemaName).getSchemaComponents();
        schemaComponents.add(schemaComponent);
    }

    public void removeSchemaItem(SchemaComponent schemaComponent, SchemaItem schemaItem)
    {
        List<SchemaItem> schemaItems = schemaComponent.getSchemaItems();
        schemaItems.remove(schemaItem);
    }

    public void removeSchema(String schemaName)
    {
        TiMappingUtils.removeSchema(_mappingConfiguration, schemaName);
    }

    public void removeSchemaComponent(String schemaName, String schemaComponentName)
    {
        TiMappingUtils.removeSchemaComponent(_mappingConfiguration, schemaName, schemaComponentName);
    }

    public List<Schema> getSchemaDomains(boolean isTransactionSchema)
    {
        return getSchemaDomains(false, isTransactionSchema);
    }

    public List<Schema> getSchemaDomains(Boolean addEmptySelection, boolean isTransactionSchema)
    {
        List<Schema> schemas = new ArrayList<>();

        if (addEmptySelection)
        {
            Schema schema = new Schema();
            schema.setName("");
            schemas.add(schema);
        }

        for (Schema schema : _mappingConfiguration.getSchemas())
        {
            String schemaName = schema.getName();

            if (isTransactionSchema && (schemaName.equals("OpcenterOutbound") || schemaName.equals("KafkaJson")))
            {
                schemas.add(schema);
            }
            else if (!isTransactionSchema && !schemaName.equals("OpcenterOutbound") && !schemaName.equals("KafkaJson"))
            {
                if (schemaName.equals("TiMapping") || schemaName.equals("TiMappingSet"))
                {
                    continue;
                }
                schemas.add(schema);
            }
        }
        return schemas;
    }

    public boolean validateSchema(String schemaName, String schemaComponentName)
    {
        SchemaComponent schemaComponent = getMappingManager().getSchemaComponentByName(schemaName, schemaComponentName);
        return schemaComponent != null;
    }

    public List<String> getSourceData(String originalMappingSetName)
    {
        SchemaItem sourceSchema = getSchemaItem(SCHEMA_TI_MAPPING_SET, originalMappingSetName, SCHEMA_ITEM_SOURCE, false);
        if (sourceSchema.getName() == null || sourceSchema.getName().isEmpty())
        {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(sourceSchema.getUnit().split(";")));
    }

    public SchemaComponent editMappingSet(String originalSchemaComponentName, String newMappingSetName, List<String> sourceSchemaName, String targerSchemaName, ListDataProvider<SchemaComponent> dataProvider, String ddlScenario)
    {
        String sourceNameCombine = "";
        for (String sourceName : sourceSchemaName)
        {
            sourceNameCombine += sourceNameCombine.isEmpty() ? sourceName : ";" + sourceName;
        }

        SchemaItem sourceSchemaItem = TiMappingUtils.getSchemaItem(_mappingConfiguration, SCHEMA_TI_MAPPING_SET, originalSchemaComponentName, SCHEMA_ITEM_SOURCE, false);
        sourceSchemaItem.setUnit(sourceNameCombine);

        SchemaItem targetSchemaItem = TiMappingUtils.getSchemaItem(_mappingConfiguration, SCHEMA_TI_MAPPING_SET, originalSchemaComponentName, SCHEMA_ITEM_TARGET, false);
        targetSchemaItem.setUnit(targerSchemaName);

        SchemaComponent schemaComponent = TiMappingUtils.getSchemaComponent(_mappingConfiguration, SCHEMA_TI_MAPPING_SET, originalSchemaComponentName, false);
        schemaComponent.setName(newMappingSetName);

        for (SchemaComponent schemaComponent2 : dataProvider.getItems())
        {
            if (schemaComponent2.getName().equalsIgnoreCase(originalSchemaComponentName))
            {
                schemaComponent2.setName(newMappingSetName);
                schemaComponent2.setDescription(ddlScenario);
                for (SchemaItem schemaItem : schemaComponent2.getSchemaItems())
                {
                    if (schemaItem.getName().equalsIgnoreCase(SCHEMA_ITEM_SOURCE))
                    {
                        schemaItem.setUnit(sourceNameCombine);
                    }
                }
                return schemaComponent2;
            }
        }

        //MappingSet:
        List<MappingSet> mappingSets = getMappingSet();
        for (MappingSet mappingSet : mappingSets)
        {
            if (mappingSet.getName().equalsIgnoreCase(originalSchemaComponentName))
            {
                mappingSet.setName(newMappingSetName);
            }
        }

        return schemaComponent;
    }

    public SchemaComponent storeMappingSet(String mappingSetName, List<String> sourceSchemaData, String targetSchema, boolean isAddhoc, String ddlScenario)
    {
        //store schema
        Schema schema = getSchema(SCHEMA_TI_MAPPING_SET);
        SchemaComponent schemaComponent1 = null;
        if (schema != null)
        {
            if (isAddhoc)
            {
                String source = "";
                for (String source2 : sourceSchemaData)
                {
                    source += source.isEmpty() ? source2 : ";" + source2;
                }

                schemaComponent1 = getSchemaComponent(schema.getName(), mappingSetName, true);

                SchemaItem schemaItemSource = getSchemaItem(schema.getName(), mappingSetName, "Source", true);
                schemaItemSource.setUnit(source);

                SchemaItem schemaItemTarget = getSchemaItem(schema.getName(), mappingSetName, "Target", true);
                schemaItemTarget.setUnit(targetSchema);
            }
            else
            {
                schemaComponent1 = getMappingManager().getSchemaComponentByName(schema.getName(), mappingSetName);
                if (schemaComponent1 == null)
                {
                    schemaComponent1 = new SchemaComponent();
                    schemaComponent1.withName(mappingSetName);
                    schemaComponent1.setDescription(ddlScenario);
                    schema.getSchemaComponents().add(schemaComponent1);
                }
                SchemaItem sourceSchemaItem = getSchemaItem(schemaComponent1, "Source");
                if (sourceSchemaItem == null)
                {
                    sourceSchemaItem = new SchemaItem();
                    sourceSchemaItem.withId(UUID.randomUUID().toString());
                    sourceSchemaItem.withName("Source");
                    schemaComponent1.getSchemaItems().add(sourceSchemaItem);
                }
                String source = "";

                for (String source2 : sourceSchemaData)
                {
                    source += source.isEmpty() ? source2 : ";" + source2;
                }

                sourceSchemaItem.setUnit(source);

                SchemaItem targetSchemaItem = getSchemaItem(schemaComponent1, "Target");
                if (targetSchemaItem == null)
                {
                    targetSchemaItem = new SchemaItem();
                    targetSchemaItem.withId(UUID.randomUUID().toString());
                    targetSchemaItem.withName("Target");
                    schemaComponent1.getSchemaItems().add(targetSchemaItem);
                }
                targetSchemaItem.setUnit(targetSchema);
            }
        }

        //add mapping set
        String[] split = targetSchema.split("\\" + CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR);
        if (split.length > 1)
        {
            MappingSet newMappingSet = new MappingSet();
            newMappingSet.setName(mappingSetName);

            String schemaName = split[0];
            String schemaComponentName = split[1];
            Schema schema2 = getSchema(schemaName);
            SchemaComponent schemaComponent = getSchemaComponent(schema2, schemaComponentName);

            if (isAddhoc)
            {
                MappingSet tempMappingSet = new MappingSet();
                tempMappingSet.withName(newMappingSet.getName());

                for (Mapping mapping : newMappingSet.getMappings())
                {
                    MappingWrapper tempMapping = new MappingWrapper();
                    tempMapping.withSources(mapping.getSources());
                    tempMapping.withTarget(mapping.getTarget());
                    tempMapping.setConversionId(mapping.getConversionId());

                    tempMappingSet.withMappings(tempMapping);
                    try
                    {
                        new Thread();
                        Thread.sleep(10);
                    }
                    catch (InterruptedException e)
                    {
                        e.printStackTrace();
                    }
                }

                _tempMappingSets.add(tempMappingSet);

                _mappingConfiguration.getMappingSets().add(newMappingSet);
            }
            else
            {
                List<SchemaItem> schemaItems = schemaComponent.getSchemaItems();
                for (SchemaItem schemaItem : schemaItems)
                {
                    SchemaItemRef targetSchemaItemRef = new SchemaItemRef();
                    targetSchemaItemRef.withSchemaId(schema2.getId());
                    targetSchemaItemRef.withSchemaComponentId(schemaComponent.getId());
                    targetSchemaItemRef.withSchemaItemId(schemaItem.getId());

                    MappingWrapper newMapping = new MappingWrapper();
                    newMapping.withTarget(targetSchemaItemRef);
                    newMappingSet.getMappings().add(newMapping);

                    try
                    {
                        new Thread();
                        Thread.sleep(10);
                    }
                    catch (InterruptedException e)
                    {
                        e.printStackTrace();
                    }
                }
            }

            List<MappingSet> mappingSets = getMappingSet();
            MappingSet toBeRemove = null;
            for (MappingSet mappingSet : mappingSets)
            {
                if (mappingSet.getName().equals(mappingSetName))
                {
                    toBeRemove = mappingSet;
                }
            }
            if (toBeRemove != null)
            {
                mappingSets.remove(toBeRemove);
            }

            mappingSets.add(newMappingSet);
        }

        return schemaComponent1;
    }

    /*public TransactionManager getTransactionManager()
    {
        return _transactionManager;
    }*/

    /**
     * SETTER: used by TransactionMappingSet UI to determine if auto insert target is required upon create new MappingSet
     *
     * @param value
     */
    public void setAutoInsertTarget(boolean value)
    {
        _autoInsertTarget = value;
    }

    /**
     * GETTER: used by TransactionMappingSet UI to determine if auto insert target is required upon create new MappingSet
     *
     * @return _autoInsertTarget
     */
    public boolean isAutoInsertTargetRequired()
    {
        return _autoInsertTarget;
    }

    public SchemaComponent storeMappingSetDoNotAutoInsert(String mappingSetName, List<String> sourceSchemaData, String targetSchema, String ddlScenario)
    {
        //store schema
        Schema schema = getSchema(SCHEMA_TI_MAPPING_SET);
        SchemaComponent schemaComponent1 = null;
        if (schema != null)
        {
            schemaComponent1 = getMappingManager().getSchemaComponentByName(schema.getName(), mappingSetName);
            if (schemaComponent1 == null)
            {
                schemaComponent1 = new SchemaComponent();
                schemaComponent1.withName(mappingSetName);
                schemaComponent1.setDescription(ddlScenario);
                schema.getSchemaComponents().add(schemaComponent1);
            }
            SchemaItem sourceSchemaItem = getSchemaItem(schemaComponent1, "Source");
            if (sourceSchemaItem == null)
            {
                sourceSchemaItem = new SchemaItem();
                sourceSchemaItem.withId(UUID.randomUUID().toString());
                sourceSchemaItem.withName("Source");
                schemaComponent1.getSchemaItems().add(sourceSchemaItem);
            }
            String source = "";

            for (String source2 : sourceSchemaData)
            {
                source += source.isEmpty() ? source2 : ";" + source2;
            }

            sourceSchemaItem.setUnit(source);

            SchemaItem targetSchemaItem = getSchemaItem(schemaComponent1, "Target");
            if (targetSchemaItem == null)
            {
                targetSchemaItem = new SchemaItem();
                targetSchemaItem.withId(UUID.randomUUID().toString());
                targetSchemaItem.withName("Target");
                schemaComponent1.getSchemaItems().add(targetSchemaItem);
            }
            targetSchemaItem.setUnit(targetSchema);
        }

        //add mapping set
        String[] split = targetSchema.split("\\" + CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR);
        if (split.length > 1)
        {
            MappingSet newMappingSet = new MappingSet();
            newMappingSet.setName(mappingSetName);

            List<MappingSet> mappingSets = getMappingSet();
            MappingSet toBeRemove = null;
            for (MappingSet mappingSet : mappingSets)
            {
                if (mappingSet.getName().equals(mappingSetName))
                {
                    toBeRemove = mappingSet;
                }
            }
            if (toBeRemove != null)
            {
                mappingSets.remove(toBeRemove);
            }
            mappingSets.add(newMappingSet);
        }

        return schemaComponent1;
    }
}
