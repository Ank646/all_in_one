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

package de.znt.mapping.schema;

import de.znt.pac.ProcessAutomationController;
import de.znt.pac.mapping.MappingManager;
import de.znt.pac.mapping.data.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Class to handle application specific configurations
 */
public class TiMappingUtils
{

    public static boolean addSchema(MappingConfiguration mappingConfiguration, String schemaName)
    {
        List<Schema> schemas = mappingConfiguration.getSchemas();
        Schema schema = new Schema(UUID.randomUUID().toString(), schemaName, "", new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), "");
        return schemas.add(schema);
    }

    public static Schema getSchema(String schemaName, Boolean createIfNull)
    {
        MappingManager mappingManager = ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(MappingManager.class);
        return getSchema(mappingManager.getMappingConfigurationCopy(), schemaName, createIfNull);
    }

    public static Schema getSchema(MappingConfiguration mappingConfiguration, String schemaName, Boolean createIfNull)
    {
        List<Schema> schemas = mappingConfiguration.getSchemas();
        for (Schema schema : schemas)
        {
            if (schema.getName().equalsIgnoreCase(schemaName))
            {
                return schema;
            }
        }
        if (createIfNull)
        {
            Schema schema = new Schema(UUID.randomUUID().toString(), schemaName, "", new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), "");
            schemas.add(schema);
            return schema;
        }
        return new Schema();
    }

    public static SchemaComponent getSchemaComponent(Schema schema, String schemaComponentName, Boolean createIfNull)
    {
        List<SchemaComponent> schemaComponents = schema.getSchemaComponents();
        for (SchemaComponent schemaComponent : schemaComponents)
        {
            if (schemaComponent.getName().equalsIgnoreCase(schemaComponentName))
            {
                return schemaComponent;
            }
        }
        if (createIfNull)
        {
            SchemaComponent schemaComponent = new SchemaComponent(UUID.randomUUID().toString(), schemaComponentName, "", new ArrayList<>());
            schemaComponents.add(schemaComponent);
            return schemaComponent;
        }
        return new SchemaComponent();
    }

    public static SchemaComponent getSchemaComponent(MappingConfiguration mappingConfiguration, String schemaName, String schemaComponentName, Boolean createIfNull)
    {
        Schema schema = getSchema(mappingConfiguration, schemaName, createIfNull);
        return getSchemaComponent(schema, schemaComponentName, createIfNull);
    }

    public static SchemaItem getSchemaItem(SchemaComponent schemaComponent, String schemaItemName, Boolean createIfNull)
    {
        List<SchemaItem> schemaItems = schemaComponent.getSchemaItems();
        for (SchemaItem schemaItem : schemaItems)
        {
            if (schemaItem.getName().equalsIgnoreCase(schemaItemName))
            {
                return schemaItem;
            }
        }
        if (createIfNull)
        {
            SchemaItem schemaItem = new SchemaItem(UUID.randomUUID().toString(), schemaItemName, "", SchemaItemType.INTEGER, "");
            schemaItems.add(schemaItem);
            return schemaItem;
        }
        return null;
    }

    public static SchemaItem getSchemaItem(MappingConfiguration mappingConfiguration, String schemaName, String schemaComponentName, String schemaItemName, Boolean createIfNull)
    {
        Schema schema = getSchema(mappingConfiguration, schemaName, createIfNull);
        SchemaComponent schemaComponent = getSchemaComponent(schema, schemaComponentName, createIfNull);
        return getSchemaItem(schemaComponent, schemaItemName, createIfNull);
    }

    public static void removeSchema(MappingConfiguration mappingConfiguration, String schemaName)
    {
        List<Schema> schemas = mappingConfiguration.getSchemas();
        Schema schema = getSchema(mappingConfiguration, schemaName, false);
        schemas.remove(schema);
    }

    public static void removeSchemaComponent(MappingConfiguration mappingConfiguration, String schemaName, String schemaComponentName)
    {
        List<SchemaComponent> schemaComponents = getSchema(mappingConfiguration, schemaName, false).getSchemaComponents();
        SchemaComponent schemaComponent = getSchemaComponent(mappingConfiguration, schemaName, schemaComponentName, false);
        schemaComponents.remove(schemaComponent);
    }

}
