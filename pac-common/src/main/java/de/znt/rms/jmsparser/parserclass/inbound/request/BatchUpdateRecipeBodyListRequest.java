package de.znt.rms.jmsparser.parserclass.inbound.request;

import de.znt.rms.jmsparser.base.RequestBase;
import de.znt.rms.jmsparser.common.BatchUpdateRecipeBody;

import java.util.List;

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
public class BatchUpdateRecipeBodyListRequest
    extends RequestBase
{
    public final String version = "1.0";
    private List<BatchUpdateRecipeBody> batchUpdateRecipeBodyList;

    public BatchUpdateRecipeBodyListRequest()
    {
    }

    public List<BatchUpdateRecipeBody> getBatchUpdateRecipeBodyList()
    {
        return this.batchUpdateRecipeBodyList;
    }

    public void setBatchUpdateRecipeBodyList(List<BatchUpdateRecipeBody> batchUpdateRecipeBodyList)
    {
        this.batchUpdateRecipeBodyList = batchUpdateRecipeBodyList;
    }
}