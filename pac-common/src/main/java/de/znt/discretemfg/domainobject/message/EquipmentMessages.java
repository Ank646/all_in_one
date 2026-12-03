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

package de.znt.discretemfg.domainobject.message;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Class representing a Equipment Messages.
 */
public class EquipmentMessages
    extends DomainObjectImpl
{
    private static final long serialVersionUID = 1L;

    public static final DomainObjectType TYPE = new DomainObjectType("EquipmentMessages");

    public final static String DATE_FORMAT = "yyyyMMdd-HHmmss";
    // Thread save counter to enumerate created Ids.
    private static AtomicInteger cnt = new AtomicInteger();

    public static final String INSTRUCTION_TYPE = "Type";
    public static final String DESCRIPTION = "Description";
    public static final String RESULT = "Result";

    public enum Type {
        Warn, Error, Info
    }

    public enum Result {
        Cancel, Confirm
    }

    public EquipmentMessages()
    {
        super(new SimpleDateFormat(DATE_FORMAT).format(new Date(System.currentTimeMillis())) + "_" + cnt.getAndIncrement(), TYPE);
    }

    /**
     * Constructor
     * @param type of instruction
     * @param description description of the operator instruction
     */
    public EquipmentMessages(Type type, String description)
    {
        this();
        setDescription(description);
        setType(type);
    }

    public void setType(Type type)
    {
        logInfo("setType: $type");
        getPropertyContainer().setString(INSTRUCTION_TYPE, type.name());
    }

    public Type getType()
    {
        return Type.valueOf(getPropertyContainer().getString(INSTRUCTION_TYPE, ""));
    }

    public void setDescription(String description)
    {
        logInfo("setDescription: $description");
        getPropertyContainer().setString(DESCRIPTION, description);
    }

    public String getDescription()
    {
        return getPropertyContainer().getString(DESCRIPTION, "");
    }

    public void setResult(Result result)
    {
        logInfo("setResult: $result");
        getPropertyContainer().setString(RESULT, result.name());
    }

    public Result getResult()
    {
        String stringResult = getPropertyContainer().getString(RESULT, "");
        if (stringResult.isEmpty())
        {
            return null;
        }
        return Result.valueOf(stringResult);
    }
}
