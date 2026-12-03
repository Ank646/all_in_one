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

package de.znt.services.emap.operation;

import de.znt.services.base.ServiceException;
import de.znt.pac.TiEmapConstant;
import de.znt.services.emap.operation.schema.G84StripMapData;
import de.znt.services.restclient.operation.RestClientResponseBase;
import java.util.LinkedHashMap;
import java.util.Scanner;

public class GetStripMapResponseInPlainText
    extends RestClientResponseBase
{

    private String stripMap;

    private G84StripMapData g84StripMapData = new G84StripMapData();

    public void parseStripMapData()
        throws ServiceException
    {
        LinkedHashMap<String, String> content = new LinkedHashMap<>();
        Scanner scanner = new Scanner(stripMap);
        while (scanner.hasNextLine())
        {
            String line = scanner.nextLine();
            String[] parts = line.split("=");
            if (parts.length > 1)
            {
                content.put(parts[0], parts[1]);
            }
            else if (parts.length == 1)
            {
                //empty line, skip it
            }
            else
            {
                throw new ServiceException("Invalid data line: [" + line + "]");
            }
        }

        String errorMessage = content.get(TiEmapConstant.ERROR_MESSAGE);
        setErrorMessage(errorMessage);

        String stripId = content.get(TiEmapConstant.STRIP_ID);
        String stripSequence = content.get(TiEmapConstant.STRIP_SEQUENCE);
        String originLocation = content.get(TiEmapConstant.ORIGIN_LOCATION);
        String rows = content.get(TiEmapConstant.ROWS);
        String columns = content.get(TiEmapConstant.COLUMNS);
        g84StripMapData.setStripId(stripId);
        g84StripMapData.setStripSequence(stripSequence);
        g84StripMapData.setOriginLocation(originLocation);
        g84StripMapData.setRows(rows);
        g84StripMapData.setColumns(columns);

        LinkedHashMap<String, G84StripMapData.Cell> cells = new LinkedHashMap<>();
        content.forEach((key, value) -> {
            if (key.startsWith(TiEmapConstant.CELL_GRADE))
            {
                String cellId = key.substring(key.indexOf(".") + 1);
                String[] grades = value.split(",");
                G84StripMapData.Cell cell = cells.getOrDefault(cellId, new G84StripMapData.Cell());
                cell.setCellGrade(grades);
                cells.put(cellId, cell);
            }
            else if (key.startsWith(TiEmapConstant.CELL_STATUS))
            {
                String cellId = key.substring(key.indexOf(".") + 1);
                String[] statuses = value.split(",");
                G84StripMapData.Cell cell = cells.getOrDefault(cellId, new G84StripMapData.Cell());
                cell.setCellStatus(statuses);
                cells.put(cellId, cell);
            }
        });

        g84StripMapData.setCells(cells);
    }

    public String getStripMap()
    {
        return stripMap;
    }

    public void setStripMap(String stripMap)
    {
        this.stripMap = stripMap;
    }

    public G84StripMapData getG84StripMapData()
    {
        return g84StripMapData;
    }

    public void setG84StripMapData(G84StripMapData g84StripMapData)
    {
        this.g84StripMapData = g84StripMapData;
    }
}