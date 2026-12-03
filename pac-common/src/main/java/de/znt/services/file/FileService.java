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

package de.znt.services.file;

import de.znt.services.base.ServiceException;
import jcifs.smb.SmbFile;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public interface FileService
{
    public boolean transferFile(Path sourceFilePath, Path destinationFilePath)
        throws ServiceException;

    public boolean moveFile(Path sourceDirectory, Path destinationDirectory)
        throws ServiceException;

    public void moveSmbFile(SmbFile sourceDirectory, SmbFile destinationDirectory)
        throws ServiceException;

    public Map<SmbFile, SmbFile> generateSmbFile(String remotePath, String localPath, String username, String usernameDestination, String password, String passwordDestination)
        throws ServiceException;

    public List<String> listFiles(String remotePath, String username, String encryptedPassword)
        throws ServiceException;

    public byte[] readFile(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException;

    public void saveFile(String remotePath, String filename, byte[] fileContent, String username, String encryptedPassword)
        throws ServiceException;

    public void deleteFile(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException;

    public List<String> unTarArchiveFile(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException;

    public List<String> unTarArchiveFile(String remotePath, byte[] fileContent, String username, String encryptedPassword)
        throws ServiceException;

    public List<String> unZipArchiveFile(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException;

    public List<String> unZipArchiveFile(String remotePath, byte[] fileContent, String username, String encryptedPassword)
        throws ServiceException;

    public boolean isFileExists(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException;

    public byte[] compressTarArchiveFile(String remotePath, List<String> filenameList, String username, String encryptedPassword)
        throws ServiceException;

    public byte[] compressZipArchiveFile(String remotePath, List<String> filenameList, String username, String encryptedPassword)
        throws ServiceException;

    public boolean isFolderExists(String remotePath, String username, String encryptedPassword)
        throws ServiceException;

    public void createFolder(String remotePath, String username, String encryptedPassword)
        throws ServiceException;
}
