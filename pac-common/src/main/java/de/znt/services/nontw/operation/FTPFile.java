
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

package de.znt.services.nontw.operation;

import jakarta.xml.bind.annotation.*;


/**
 * &lt;p&gt;Java class for anonymous complex type.
 * 
 * &lt;p&gt;The following schema fragment specifies the expected content contained within this class.
 * 
 * &lt;pre&gt;
 * &amp;lt;complexType&amp;gt;
 *   &amp;lt;complexContent&amp;gt;
 *     &amp;lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType"&amp;gt;
 *       &amp;lt;sequence&amp;gt;
 *         &amp;lt;element name="FTPDir" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="UploadFileName" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="DestFileName" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *       &amp;lt;/sequence&amp;gt;
 *     &amp;lt;/restriction&amp;gt;
 *   &amp;lt;/complexContent&amp;gt;
 * &amp;lt;/complexType&amp;gt;
 * &lt;/pre&gt;
 * 
 * 
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
    "ftpDir",
    "uploadFileName",
    "destFileName"
})
@XmlRootElement(name = "FTPFile")
public class FTPFile {

    @XmlElement(name = "FTPDir")
    protected String ftpDir;
    @XmlElement(name = "UploadFileName")
    protected String uploadFileName;
    @XmlElement(name = "DestFileName")
    protected String destFileName;

    /**
     * Gets the value of the ftpDir property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getFTPDir() {
        return ftpDir;
    }

    /**
     * Sets the value of the ftpDir property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setFTPDir(String value) {
        this.ftpDir = value;
    }

    /**
     * Gets the value of the uploadFileName property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getUploadFileName() {
        return uploadFileName;
    }

    /**
     * Sets the value of the uploadFileName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setUploadFileName(String value) {
        this.uploadFileName = value;
    }

    /**
     * Gets the value of the destFileName property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getDestFileName() {
        return destFileName;
    }

    /**
     * Sets the value of the destFileName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setDestFileName(String value) {
        this.destFileName = value;
    }

}
