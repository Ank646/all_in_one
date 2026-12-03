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

package de.znt.services.emap.operation.schema;

import java.util.LinkedHashMap;

public class G84StripMapData
{
    private String stripId;
    private String stripSequence;
    private String originLocation;
    private String rows;
    private String columns;
    LinkedHashMap<String, Cell> cells = new LinkedHashMap<>();

    public void setStripId(String stripId)
    {
        this.stripId = stripId;
    }

    public String getStripId()
    {
        return stripId;
    }

    public String getStripSequence()
    {
        return stripSequence;
    }

    public void setStripSequence(String stripSequence)
    {
        this.stripSequence = stripSequence;
    }

    public String getOriginLocation()
    {
        return originLocation;
    }

    public void setOriginLocation(String originLocation)
    {
        this.originLocation = originLocation;
    }

    public String getRows()
    {
        return rows;
    }

    public void setRows(String rows)
    {
        this.rows = rows;
    }

    public String getColumns()
    {
        return columns;
    }

    public void setColumns(String columns)
    {
        this.columns = columns;
    }

    public void setCells(LinkedHashMap<String, Cell> cells)
    {
        this.cells = cells;
    }

    public LinkedHashMap<String, Cell> getCells()
    {
        return cells;
    }

    public static class Cell
    {
        private String[] cellGrade;
        private String[] cellStatus;

        public String[] getCellStatus()
        {
            return cellStatus;
        }

        public void setCellStatus(String[] cellStatus)
        {
            this.cellStatus = cellStatus;
        }

        public String[] getCellGrade()
        {
            return cellGrade;
        }

        public void setCellGrade(String[] cellGrade)
        {
            this.cellGrade = cellGrade;
        }
    }
}
