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

import de.znt.pac.crypto.PacCryptor;
import de.znt.pac.util.TiUtils;
import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.util.crypto.CryptoException;
import de.znt.util.error.ErrorManager;
import jcifs.smb.*;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.utils.IOUtils;

import java.io.*;
import java.net.MalformedURLException;
import java.net.UnknownHostException;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class FileServiceImpl
    implements FileService, ExternalService
{
    String _name;
    //    JcifsServiceImpl _jcifsService;

    public FileServiceImpl(String name)//, JcifsServiceImpl jcifsService)
    {
        _name = name;
        //        _jcifsService = jcifsService;
    }

    @Override
    public boolean transferFile(Path sourceDirectory, Path destinationDirectory)
        throws ServiceException
    {
        if (!Files.exists(destinationDirectory))
        {
            try
            {
                Files.createDirectories(destinationDirectory);
            }
            catch (IOException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
        }

        File[] files = sourceDirectory.toFile().listFiles();
        if (files != null)
        {
            for (File file : files)
            {
                if (file.isFile())
                {
                    try
                    {
                        Files.move(file.toPath(), destinationDirectory.resolve(file.getName()), StandardCopyOption.REPLACE_EXISTING);
                    }
                    catch (IOException e)
                    {
                        ErrorManager.handleError(e, this);
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @Override
    public boolean moveFile(Path sourceDirectory, Path destinationDirectory)
        throws ServiceException
    {
        if (!Files.exists(destinationDirectory))
        {
            try
            {
                Files.createDirectories(destinationDirectory);
            }
            catch (IOException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmsss");
        Date date = new Date(System.currentTimeMillis());

        String today = sdf.format(date);

        File[] files = sourceDirectory.toFile().listFiles();
        if (files != null)
        {
            for (File file : files)
            {
                if (file.isFile())
                {
                    try
                    {
                        String fileNameWithoutExtension = file.getName().substring(0, file.getName().lastIndexOf("."));

                        String fileExtension = file.getName().substring(file.getName().lastIndexOf("."));

                        String newFileName = fileNameWithoutExtension + "_" + today + fileExtension;

                        //through SMB File transfer
                        Files.move(file.toPath(), destinationDirectory.resolve(newFileName), StandardCopyOption.REPLACE_EXISTING);
                    }
                    catch (IOException e)
                    {
                        ErrorManager.handleError(e, this);
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @Override
    public void moveSmbFile(SmbFile sourceDirectory, SmbFile destinationDirectory)
        throws ServiceException
    {
        try
        {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmsss");
            Date date = new Date(System.currentTimeMillis());
            String today = sdf.format(date);

            String fileName = destinationDirectory.getPath().toString();
            String fileNameWithoutExtension = fileName.substring(0, fileName.lastIndexOf("."));
            String fileExtension = fileName.substring(fileName.lastIndexOf("."));
            String newFileName = fileNameWithoutExtension + "_" + today + fileExtension;

            NtlmPasswordAuthentication auth = (NtlmPasswordAuthentication) destinationDirectory.getPrincipal();
            SmbFile parentDirectory = new SmbFile(destinationDirectory.getParent(), auth);
            try
            {
                if (!parentDirectory.exists())
                {
                    parentDirectory.mkdirs();
                }
            }
            catch (Exception e)
            {
                e.printStackTrace();
            }

            InputStream in = sourceDirectory.getInputStream();

            SmbFile newFile = new SmbFile(newFileName, auth);
            SmbFileOutputStream out = new SmbFileOutputStream(newFile);

            byte[] buffer = new byte[1024];
            int length;
            while ((length = in.read(buffer)) > 0)
            {
                out.write(buffer, 0, length);
            }

            in.close();
            out.close();
            sourceDirectory.delete();
        }
        catch (IOException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }
    }

    @Override
    public Map<SmbFile, SmbFile> generateSmbFile(String remotePath, String localPath, String username, String usernameDestination, String encryptedPassword, String destinationEncryptedPassword)
        throws ServiceException
    {
        NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);

        NtlmPasswordAuthentication authDestination = getNtlmPasswordAuthentication(usernameDestination, destinationEncryptedPassword);

/*        if (!remotePath.endsWith("/"))
        {
            remotePath += "/";
        }*/

        SmbFile remoteFolder = null;
        SmbFile[] files = null;
        Map<SmbFile, SmbFile> parameters = new HashMap<>();
        try
        {
            remoteFolder = new SmbFile(remotePath, auth);
            files = remoteFolder.listFiles();

            if (files != null && files.length > 0)
            {
                for (SmbFile file : files)
                {
                    if (!file.isDirectory())
                    {
                        String fileName = file.getName();
                        SmbFile remoteFile = new SmbFile(remotePath + fileName, auth);
                        SmbFile localFile = new SmbFile(localPath + fileName, authDestination);

                        parameters.put(remoteFile, localFile);

                    }
                }
            }
        }
        catch (MalformedURLException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }
        catch (SmbException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }

        return parameters;
    }

    @Override
    public List<String> listFiles(String remotePath, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        List<String> filenameList = null;
        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                SmbFile remoteFolder = createSmbFile(remotePath, auth);
                SmbFile[] files = remoteFolder.listFiles();
                filenameList = Arrays.stream(files).map(SmbFile::getName).collect(Collectors.toList());
                return filenameList;
            }
            catch (IOException ignored) {}

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                Path drivePath = Paths.get(driveLetter + ":" + driveSubPath);
                try (Stream<Path> stream = Files.list(drivePath))
                {
                    filenameList = stream.map(Path::getFileName)
                                        .map(Path::toString)
                                        .collect(Collectors.toList());
                }
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                unmapNetworkDrive(driveLetter);
            }
        }
        else
        {
            try
            {
                Path localPath = Paths.get(remotePath);
                try (Stream<Path> stream = Files.list(localPath))
                {
                    filenameList = stream.map(Path::getFileName)
                                        .map(Path::toString)
                                        .collect(Collectors.toList());
                }
            }
            catch (IOException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
        }

        return filenameList;
    }

    private SmbFile findFileIgnoringExtension(SmbFile folder, String fileNameWithoutExtension)
        throws IOException
    {
        SmbFile[] files = folder.listFiles(new SmbFileFilter()
        {
            @Override
            public boolean accept(SmbFile file)
                throws SmbException
            {
                String name = file.getName();
                int dotIndex = name.lastIndexOf('.');

                if (dotIndex > 0)
                {
                    // File has an extension
                    String baseName = name.substring(0, dotIndex);
                    return baseName.equalsIgnoreCase(fileNameWithoutExtension);
                }
                else if (dotIndex < 0)
                {
                    // File has no extension - compare entire filename
                    return name.equalsIgnoreCase(fileNameWithoutExtension);
                }

                return false;
            }
        });

        if (files != null && files.length > 0)
        {
            return files[0]; // Assuming there's only one match
        }

        return null; // File not found
    }

    private Path findLocalFileIgnoringExtension(Path localFolderPath, String filename)
        throws IOException
    {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(localFolderPath))
        {
            for (Path file : stream)
            {
                if (file.getFileName().toString().split("\\.")[0].equalsIgnoreCase(filename))
                {
                    return file;
                }
            }
        }
        throw new IOException("File not found: " + filename);
    }

    @Override
    public byte[] readFile(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                SmbFile smbFile = createSmbFile(remotePath + filename, auth);
                try (SmbFileInputStream in = new SmbFileInputStream(smbFile))
                {
                    ByteArrayOutputStream buf = new ByteArrayOutputStream();
                    byte[] b = new byte[65536];
                    int n;
                    while ((n = in.read(b)) != -1) { buf.write(b, 0, n); }
                    return buf.toByteArray();
                }
            }
            catch (IOException ignored) {}

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                Path localFolder = Paths.get(driveLetter + ":" + driveSubPath);
                Path filePath = localFolder.resolve(filename);
                return Files.readAllBytes(filePath);
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                unmapNetworkDrive(driveLetter);
            }
        }
        else
        {
            try
            {
                Path localFilePath = Paths.get(remotePath, filename);
                return Files.readAllBytes(localFilePath);
            }
            catch (IOException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
        }
    }

    @Override
    public void saveFile(String remotePath, String filename, byte[] fileContent, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                SmbFile smbFile = createSmbFile(remotePath + filename, auth);
                try (SmbFileOutputStream out = new SmbFileOutputStream(smbFile))
                {
                    out.write(fileContent);
                }
                return;
            }
            catch (IOException ignored) {}

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                Path filePath = Paths.get(driveLetter + ":" + driveSubPath, filename);
                Files.write(filePath, fileContent, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                unmapNetworkDrive(driveLetter);
            }
            return;
        }

        try
        {
            Path localFilePath = Paths.get(remotePath, filename);
            Files.write(localFilePath, fileContent, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        }
        catch (IOException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }
    }

    @Override
    public void deleteFile(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                SmbFile smbFile = createSmbFile(remotePath + filename, auth);
                if (smbFile.exists()) { smbFile.delete(); }
                return;
            }
            catch (IOException ignored) {}

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                Path filePath = Paths.get(driveLetter + ":" + driveSubPath, filename);
                Files.deleteIfExists(filePath);
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                unmapNetworkDrive(driveLetter);
            }
            return;
        }

        try
        {
            Path localFilePath = Paths.get(remotePath, filename);
            Files.deleteIfExists(localFilePath);
        }
        catch (IOException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }
    }

    @Override
    public List<String> unTarArchiveFile(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        List<String> extractedFiles = new ArrayList<>();

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                SmbFile smbFile = createSmbFile(remotePath + filename, auth);
                try (TarArchiveInputStream tarIn = new TarArchiveInputStream(smbFile.getInputStream()))
                {
                    TarArchiveEntry entry;
                    while ((entry = (TarArchiveEntry) tarIn.getNextEntry()) != null)
                    {
                        String entryName = entry.getName();
                        extractedFiles.add(entryName);
                        SmbFile outputFile = createSmbFile(remotePath + entryName, auth);
                        SmbFile parent = createSmbFile(outputFile.getParent(), auth);
                        if (!parent.exists()) { parent.mkdirs(); }
                        if (!entry.isDirectory())
                        {
                            try (SmbFileOutputStream fos = new SmbFileOutputStream(outputFile))
                            {
                                byte[] buf = new byte[65536];
                                int n;
                                while ((n = tarIn.read(buf)) > 0) { fos.write(buf, 0, n); }
                            }
                        }
                    }
                }
                return extractedFiles;
            }
            catch (IOException ignored) { extractedFiles.clear(); }

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            Path tempDir = null;
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                String destPath = driveLetter + ":" + driveSubPath;
                Path tarFilePath = Paths.get(destPath, filename);
                tempDir = Files.createTempDirectory("tar_extract_");
                try (TarArchiveInputStream tarIn = new TarArchiveInputStream(Files.newInputStream(tarFilePath)))
                {
                    TarArchiveEntry entry;
                    while ((entry = (TarArchiveEntry) tarIn.getNextEntry()) != null)
                    {
                        String entryName = entry.getName();
                        extractedFiles.add(entryName);
                        Path outPath = tempDir.resolve(entryName).normalize();
                        if (entry.isDirectory())
                        {
                            Files.createDirectories(outPath);
                        }
                        else
                        {
                            Files.createDirectories(outPath.getParent());
                            Files.deleteIfExists(outPath);
                            Files.copy(tarIn, outPath);
                        }
                    }
                }
                runProcess("robocopy", tempDir.toAbsolutePath().toString(), destPath,
                    "/E", "/MT:32", "/NFL", "/NDL", "/NJH", "/NJS");
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                if (tempDir != null)
                {
                    try
                    {
                        Files.walk(tempDir).sorted(Comparator.reverseOrder())
                            .forEach(p -> { try { Files.delete(p); } catch (Exception ignored2) {} });
                    }
                    catch (Exception ignored2) {}
                }
                unmapNetworkDrive(driveLetter);
            }
            return extractedFiles;
        }

        try (TarArchiveInputStream tarIn = new TarArchiveInputStream(Files.newInputStream(Paths.get(remotePath, filename))))
        {
            TarArchiveEntry entry;
            while ((entry = (TarArchiveEntry) tarIn.getNextEntry()) != null)
            {
                String entryName = entry.getName();
                extractedFiles.add(entryName);
                Path outputFile = Paths.get(remotePath, entryName);
                Files.createDirectories(outputFile.getParent());
                if (entry.isDirectory())
                {
                    Files.createDirectories(outputFile);
                }
                else
                {
                    Files.deleteIfExists(outputFile);
                    Files.copy(tarIn, outputFile);
                }
            }
        }
        catch (IOException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }

        return extractedFiles;
    }

    @Override
    public List<String> unTarArchiveFile(String remotePath, byte[] fileContent, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        List<String> extractedFiles = new ArrayList<>();

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                try (TarArchiveInputStream tarIn = new TarArchiveInputStream(new ByteArrayInputStream(fileContent)))
                {
                    TarArchiveEntry entry;
                    while ((entry = (TarArchiveEntry) tarIn.getNextEntry()) != null)
                    {
                        String entryName = entry.getName();
                        extractedFiles.add(entryName);
                        SmbFile outputFile = createSmbFile(remotePath + entryName, auth);
                        SmbFile parent = createSmbFile(outputFile.getParent(), auth);
                        if (!parent.exists()) { parent.mkdirs(); }
                        if (!entry.isDirectory())
                        {
                            try (SmbFileOutputStream fos = new SmbFileOutputStream(outputFile))
                            {
                                byte[] buf = new byte[65536];
                                int n;
                                while ((n = tarIn.read(buf)) > 0) { fos.write(buf, 0, n); }
                            }
                        }
                    }
                }
                return extractedFiles;
            }
            catch (IOException ignored) { extractedFiles.clear(); }

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            Path tempDir = null;
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                String destPath = driveLetter + ":" + driveSubPath;
                tempDir = Files.createTempDirectory("tar_extract_");
                try (TarArchiveInputStream tarIn = new TarArchiveInputStream(new ByteArrayInputStream(fileContent)))
                {
                    TarArchiveEntry entry;
                    while ((entry = (TarArchiveEntry) tarIn.getNextEntry()) != null)
                    {
                        String entryName = entry.getName();
                        extractedFiles.add(entryName);
                        Path outPath = tempDir.resolve(entryName).normalize();
                        if (entry.isDirectory())
                        {
                            Files.createDirectories(outPath);
                        }
                        else
                        {
                            Files.createDirectories(outPath.getParent());
                            Files.deleteIfExists(outPath);
                            Files.copy(tarIn, outPath);
                        }
                    }
                }
                runProcess("robocopy", tempDir.toAbsolutePath().toString(), destPath,
                    "/E", "/MT:32", "/NFL", "/NDL", "/NJH", "/NJS");
                return extractedFiles;
            }
            catch (IOException | InterruptedException e)
            {
                Throwable cause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(cause.getMessage());
            }
            finally
            {
                if (tempDir != null)
                {
                    try
                    {
                        Files.walk(tempDir).sorted(Comparator.reverseOrder())
                            .forEach(p -> { try { Files.delete(p); } catch (Exception ignored2) {} });
                    }
                    catch (Exception ignored2) {}
                }
                unmapNetworkDrive(driveLetter);
            }
        }

        try (TarArchiveInputStream tarIn = new TarArchiveInputStream(new ByteArrayInputStream(fileContent)))
        {
            TarArchiveEntry entry;
            while ((entry = (TarArchiveEntry) tarIn.getNextEntry()) != null)
            {
                String entryName = entry.getName();
                extractedFiles.add(entryName);
                Path outputFile = Paths.get(remotePath, entryName);
                Files.createDirectories(outputFile.getParent());
                if (entry.isDirectory())
                {
                    Files.createDirectories(outputFile);
                }
                else
                {
                    Files.deleteIfExists(outputFile);
                    Files.copy(tarIn, outputFile);
                }
            }
        }
        catch (IOException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }

        return extractedFiles;
    }

    @Override
    public List<String> unZipArchiveFile(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        List<String> extractedFiles = new ArrayList<>();

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                SmbFile smbFile = createSmbFile(remotePath + filename, auth);
                try (ZipInputStream zipIn = new ZipInputStream(smbFile.getInputStream()))
                {
                    ZipEntry entry;
                    while ((entry = zipIn.getNextEntry()) != null)
                    {
                        String entryName = entry.getName().replace("\\", "/");
                        extractedFiles.add(entryName);
                        if (!entry.isDirectory())
                        {
                            SmbFile outFile = createSmbFile(remotePath + entryName, auth);
                            SmbFile parent = createSmbFile(outFile.getParent(), auth);
                            if (!parent.exists()) { parent.mkdirs(); }
                            try (SmbFileOutputStream fos = new SmbFileOutputStream(outFile))
                            {
                                byte[] buf = new byte[65536];
                                int n;
                                while ((n = zipIn.read(buf)) != -1) { fos.write(buf, 0, n); }
                            }
                        }
                        zipIn.closeEntry();
                    }
                }
                return extractedFiles;
            }
            catch (IOException ignored) { extractedFiles.clear(); }

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            Path tempDir = null;
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                String destPath = driveLetter + ":" + driveSubPath;
                Path zipPath = Paths.get(destPath, filename);
                tempDir = Files.createTempDirectory("zip_extract_");
                try (ZipInputStream zipIn = new ZipInputStream(Files.newInputStream(zipPath)))
                {
                    ZipEntry entry;
                    while ((entry = zipIn.getNextEntry()) != null)
                    {
                        String entryName = entry.getName().replace("\\", "/");
                        extractedFiles.add(entryName);
                        Path outPath = tempDir.resolve(entryName).normalize();
                        if (entry.isDirectory())
                        {
                            Files.createDirectories(outPath);
                        }
                        else
                        {
                            Files.createDirectories(outPath.getParent());
                            try (OutputStream fos = Files.newOutputStream(outPath))
                            {
                                byte[] buf = new byte[65536];
                                int n;
                                while ((n = zipIn.read(buf)) != -1) { fos.write(buf, 0, n); }
                            }
                        }
                        zipIn.closeEntry();
                    }
                }
                runProcess("robocopy", tempDir.toAbsolutePath().toString(), destPath,
                    "/E", "/MT:32", "/NFL", "/NDL", "/NJH", "/NJS");
                return extractedFiles;
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                if (tempDir != null)
                {
                    try
                    {
                        Files.walk(tempDir).sorted(Comparator.reverseOrder())
                            .forEach(p -> { try { Files.delete(p); } catch (Exception ignored2) {} });
                    }
                    catch (Exception ignored2) {}
                }
                unmapNetworkDrive(driveLetter);
            }
        }

        Set<String> createdDirs = new HashSet<>();
        try (ZipInputStream zipInputStream = new ZipInputStream(Files.newInputStream(Paths.get(remotePath, filename))))
        {
            ZipEntry entry;
            while ((entry = zipInputStream.getNextEntry()) != null)
            {
                String entryName = entry.getName();
                extractedFiles.add(entryName);
                Path outputFile = Paths.get(remotePath, entryName);

                if (entry.isDirectory() || Files.isDirectory(outputFile))
                {
                    Files.createDirectories(outputFile);
                    createdDirs.add(outputFile.toString());
                    continue;
                }

                String parentPath = outputFile.getParent().toString();
                if (!createdDirs.contains(parentPath))
                {
                    Files.createDirectories(outputFile.getParent());
                    createdDirs.add(parentPath);
                }

                try (OutputStream fos = Files.newOutputStream(outputFile))
                {
                    byte[] buffer = new byte[65536];
                    int len;
                    while ((len = zipInputStream.read(buffer)) > 0)
                    {
                        fos.write(buffer, 0, len);
                    }
                }
            }
        }
        catch (IOException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }

        return extractedFiles;
    }

    @Override
    public List<String> unZipArchiveFile(String remotePath, byte[] fileContent, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        List<String> extractedFiles = new ArrayList<>();

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                try (ZipInputStream zipIn = new ZipInputStream(new ByteArrayInputStream(fileContent)))
                {
                    ZipEntry entry;
                    while ((entry = zipIn.getNextEntry()) != null)
                    {
                        String entryName = entry.getName().replace("\\", "/");
                        extractedFiles.add(entryName);
                        if (!entry.isDirectory())
                        {
                            SmbFile outFile = createSmbFile(remotePath + entryName, auth);
                            SmbFile parent = createSmbFile(outFile.getParent(), auth);
                            if (!parent.exists()) { parent.mkdirs(); }
                            try (SmbFileOutputStream fos = new SmbFileOutputStream(outFile))
                            {
                                byte[] buf = new byte[65536];
                                int n;
                                while ((n = zipIn.read(buf)) != -1) { fos.write(buf, 0, n); }
                            }
                        }
                        zipIn.closeEntry();
                    }
                }
                return extractedFiles;
            }
            catch (IOException ignored) { extractedFiles.clear(); }

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2]; // e.g. "\subdir" or ""
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            Path tempDir = null;
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                String destPath = driveLetter + ":" + driveSubPath; // e.g. "Z:\subdir" or "Z:"
                tempDir = Files.createTempDirectory("recipe_extract_");
                try (ZipInputStream zipIn = new ZipInputStream(new ByteArrayInputStream(fileContent)))
                {
                    ZipEntry entry;
                    while ((entry = zipIn.getNextEntry()) != null)
                    {
                        String entryName = entry.getName().replace("\\", "/");
                        extractedFiles.add(entryName);
                        Path outPath = tempDir.resolve(entryName).normalize();
                        if (entry.isDirectory())
                        {
                            Files.createDirectories(outPath);
                        }
                        else
                        {
                            Files.createDirectories(outPath.getParent());
                            try (OutputStream fos = Files.newOutputStream(outPath))
                            {
                                byte[] buf = new byte[65536];
                                int n;
                                while ((n = zipIn.read(buf)) != -1) { fos.write(buf, 0, n); }
                            }
                        }
                        zipIn.closeEntry();
                    }
                }
                runProcess("robocopy", tempDir.toAbsolutePath().toString(), destPath,
                    "/E", "/MT:32", "/NFL", "/NDL", "/NJH", "/NJS");
            }
            catch (IOException | InterruptedException e)
            {
                Throwable cause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(cause.getMessage());
            }
            finally
            {
                if (tempDir != null)
                {
                    try
                    {
                        Files.walk(tempDir).sorted(Comparator.reverseOrder())
                            .forEach(p -> { try { Files.delete(p); } catch (Exception ignored2) {} });
                    }
                    catch (Exception ignored2) {}
                }
                unmapNetworkDrive(driveLetter);
            }
            return extractedFiles;
        }

        InputStream byteArrayInputStream = null;
        Set<String> createdDirs = new HashSet<>();
        try
        {
            byteArrayInputStream = new ByteArrayInputStream(fileContent);

            try (ZipInputStream zipInputStream = new ZipInputStream(byteArrayInputStream))
            {
                ZipEntry entry;
                while ((entry = zipInputStream.getNextEntry()) != null)
                {
                    String entryName = entry.getName();
                    extractedFiles.add(entryName);

                    {
                        Path outputFile = Paths.get(remotePath, entryName);

                        if (entry.isDirectory() || Files.isDirectory(outputFile))
                        {
                            Files.createDirectories(outputFile);
                            createdDirs.add(outputFile.toString());
                            continue;
                        }

                        String parentPath = outputFile.getParent().toString();
                        if (!createdDirs.contains(parentPath))
                        {
                            Files.createDirectories(outputFile.getParent());
                            createdDirs.add(parentPath);
                        }

                        try (OutputStream fos = Files.newOutputStream(outputFile))
                        {
                            byte[] buffer = new byte[65536];
                            int len;
                            while ((len = zipInputStream.read(buffer)) > 0)
                            {
                                fos.write(buffer, 0, len);
                            }
                        }
                    }
                }
            }
        }
        catch (IOException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }
        finally
        {
            try
            {
                if (byteArrayInputStream != null)
                {
                    byteArrayInputStream.close();
                }
            }
            catch (IOException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
        }

        return extractedFiles;
    }

    @Override
    public boolean isFileExists(String remotePath, String filename, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                SmbFile smbFile = createSmbFile(remotePath + filename, auth);
                return smbFile.exists();
            }
            catch (IOException ignored) {}

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                Path filePath = Paths.get(driveLetter + ":" + driveSubPath, filename);
                return Files.exists(filePath);
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                unmapNetworkDrive(driveLetter);
            }
        }
        else
        {
            Path localFilePath = Paths.get(remotePath, filename);
            return Files.exists(localFilePath);
        }
    }

    @Override
    public byte[] compressTarArchiveFile(String remotePath, List<String> filenameList, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                try (TarArchiveOutputStream tarOut = new TarArchiveOutputStream(byteArrayOutputStream))
                {
                    tarOut.setLongFileMode(TarArchiveOutputStream.LONGFILE_GNU);
                    for (String filename : filenameList)
                    {
                        SmbFile smbFile = new SmbFile(remotePath + filename, auth);
                        if (smbFile.exists())
                        {
                            addSmbFileToTarArchive(tarOut, smbFile, filename);
                        }
                        else
                        {
                            throw new ServiceException("File not found: " + filename);
                        }
                    }
                    tarOut.finish();
                }
                return byteArrayOutputStream.toByteArray();
            }
            catch (ServiceException e) { throw e; }
            catch (IOException ignored) {}

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                String driveBase = driveLetter + ":" + driveSubPath;
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                try (TarArchiveOutputStream tarOut = new TarArchiveOutputStream(byteArrayOutputStream))
                {
                    tarOut.setLongFileMode(TarArchiveOutputStream.LONGFILE_GNU);
                    for (String filename : filenameList)
                    {
                        File file = new File(driveBase, filename);
                        if (file.exists())
                        {
                            addFileToTarArchive(tarOut, file, filename);
                        }
                        else
                        {
                            throw new ServiceException("File not found: " + filename);
                        }
                    }
                    tarOut.finish();
                }
                return byteArrayOutputStream.toByteArray();
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                unmapNetworkDrive(driveLetter);
            }
        }

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (TarArchiveOutputStream tarOut = new TarArchiveOutputStream(byteArrayOutputStream))
        {
            tarOut.setLongFileMode(TarArchiveOutputStream.LONGFILE_GNU);
            for (String filename : filenameList)
            {
                File file = new File(remotePath, filename);
                if (file.exists())
                {
                    addFileToTarArchive(tarOut, file, filename);
                }
                else
                {
                    throw new ServiceException("File not found: " + filename);
                }
            }
            tarOut.finish();
        }
        catch (IOException e)
        {
            throw new ServiceException("Failed to create TAR archive", e);
        }

        return byteArrayOutputStream.toByteArray();
    }

    private void addFileToTarArchive(TarArchiveOutputStream tarOut, File file, String base)
        throws IOException
    {
        String entryName = base;
        TarArchiveEntry tarEntry = new TarArchiveEntry(file, entryName);

        tarOut.putArchiveEntry(tarEntry);

        if (file.isFile())
        {
            try (FileInputStream fis = new FileInputStream(file))
            {
                IOUtils.copy(fis, tarOut);
            }
            tarOut.closeArchiveEntry();
        }
        else if (file.isDirectory())
        {
            tarOut.closeArchiveEntry();
            File[] children = file.listFiles();
            if (children != null)
            {
                for (File child : children)
                {
                    addFileToTarArchive(tarOut, child, base + "/" + child.getName());
                }
            }
        }
    }

    private void addSmbFileToTarArchive(TarArchiveOutputStream tarOut, SmbFile file, String base)
        throws IOException
    {
        String entryName = base;
        TarArchiveEntry tarEntry = new TarArchiveEntry(new File(file.getPath()), entryName);
        tarEntry.setSize(file.length());

        tarOut.putArchiveEntry(tarEntry);

        if (file.isFile())
        {
            try (SmbFileInputStream fis = new SmbFileInputStream(file))
            {
                IOUtils.copy(fis, tarOut);
            }
            tarOut.closeArchiveEntry();
        }
        else if (file.isDirectory())
        {
            tarOut.closeArchiveEntry();
            SmbFile[] children = file.listFiles();
            if (children != null)
            {
                for (SmbFile child : children)
                {
                    addSmbFileToTarArchive(tarOut, child, base + "/" + child.getName());
                }
            }
        }
    }

    @Override
    public byte[] compressZipArchiveFile(String remotePath, List<String> filenameList, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                try (ZipOutputStream zipOut = new ZipOutputStream(byteArrayOutputStream))
                {
                    for (String filename : filenameList)
                    {
                        SmbFile smbFile = new SmbFile(remotePath + filename, auth);
                        if (smbFile.exists())
                        {
                            addSmbFileToZipArchive(zipOut, smbFile, filename, auth);
                        }
                        else
                        {
                            throw new ServiceException("File not found: " + filename);
                        }
                    }
                    zipOut.finish();
                }
                return byteArrayOutputStream.toByteArray();
            }
            catch (ServiceException e) { throw e; }
            catch (IOException ignored) {}

            // Fallback: net use drive mapping via copy
            return compressZipArchiveFileViaCopy(remotePath, filenameList, username, encryptedPassword);
        }

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();

        try (ZipOutputStream zipOut = new ZipOutputStream(byteArrayOutputStream))
        {
            for (String filename : filenameList)
            {
                File file = new File(remotePath, filename);
                if (file.exists())
                {
                    addFileToZipArchive(zipOut, file, filename);
                }
                else
                {
                    throw new ServiceException("File not found: " + filename);
                }
            }
            zipOut.finish();
        }
        catch (IOException e)
        {
            throw new ServiceException("Failed to create ZIP archive", e);
        }

        return byteArrayOutputStream.toByteArray();
    }

    private byte[] compressZipArchiveFileViaCopy(String remotePath, List<String> filenameList, String username, String encryptedPassword)
        throws ServiceException
    {
        String[] comps = parseSmbUrlComponents(remotePath);
        String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
        String driveSubPath = comps[2]; // e.g. "\subdir" or ""
        String plainPassword = decryptPassword(encryptedPassword);
        char driveLetter = findFreeDriveLetter();
        Path tempDir = null;
        try
        {
            mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
            String driveBase = driveLetter + ":" + driveSubPath; // e.g. "Z:\subdir" or "Z:"
            tempDir = Files.createTempDirectory("recipe_compress_");
            for (String filename : filenameList)
            {
                String filenamePart = filename.replace("/", "\\");
                Path sourcePath = Paths.get(driveBase, filenamePart);
                Path localDest = tempDir.resolve(filename).normalize();
                Files.createDirectories(localDest.getParent());
                if (!Files.exists(sourcePath))
                {
                    throw new ServiceException("File not found: " + filename);
                }
                if (Files.isDirectory(sourcePath))
                {
                    runProcess("robocopy", sourcePath.toString(),
                        localDest.toAbsolutePath().toString(),
                        "/E", "/MT:32", "/NFL", "/NDL", "/NJH", "/NJS");
                }
                else
                {
                    runProcess("robocopy", sourcePath.getParent().toString(),
                        localDest.getParent().toAbsolutePath().toString(),
                        sourcePath.getFileName().toString(), "/MT:32", "/NFL", "/NDL", "/NJH", "/NJS");
                }
            }
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            try (ZipOutputStream zipOut = new ZipOutputStream(byteArrayOutputStream))
            {
                for (String filename : filenameList)
                {
                    Path localPath = tempDir.resolve(filename).normalize();
                    if (!Files.exists(localPath))
                    {
                        throw new ServiceException("File not found after copy: " + filename);
                    }
                    addFileToZipArchive(zipOut, localPath.toFile(), filename);
                }
                zipOut.finish();
            }
            return byteArrayOutputStream.toByteArray();
        }
        catch (IOException | InterruptedException e)
        {
            Throwable cause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(cause.getMessage());
        }
        finally
        {
            if (tempDir != null)
            {
                try
                {
                    Files.walk(tempDir).sorted(Comparator.reverseOrder())
                        .forEach(p -> { try { Files.delete(p); } catch (Exception ignored) {} });
                }
                catch (Exception ignored) {}
            }
            unmapNetworkDrive(driveLetter);
        }
    }

    private void addFileToZipArchive(ZipOutputStream zipOut, File file, String base)
        throws IOException
    {
        String entryName = file.isDirectory() ? base + "/" : base;
        ZipEntry zipEntry = new ZipEntry(entryName);

        zipOut.putNextEntry(zipEntry);

        if (file.isFile())
        {
            try (FileInputStream fis = new FileInputStream(file))
            {
                IOUtils.copy(fis, zipOut);
            }
            zipOut.closeEntry();
        }
        else if (file.isDirectory())
        {
            zipOut.closeEntry();
            File[] children = file.listFiles();
            if (children != null)
            {
                for (File child : children)
                {
                    addFileToZipArchive(zipOut, child, base + "/" + child.getName());
                }
            }
        }
    }

    private void addSmbFileToZipArchive(ZipOutputStream zipOut, SmbFile file, String base,
                                        NtlmPasswordAuthentication auth)
        throws IOException
    {
        boolean isDir = file.isDirectory();
        // Normalize base: strip trailing '/' (JCIFS getName() may include it for dirs from listFiles())
        String cleanBase = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        String entryName = isDir ? cleanBase + "/" : cleanBase;
        ZipEntry zipEntry = new ZipEntry(entryName);
        if (!isDir)
        {
            zipEntry.setSize(file.length());
        }

        zipOut.putNextEntry(zipEntry);

        if (!isDir)
        {
            try (SmbFileInputStream fis = new SmbFileInputStream(file))
            {
                // Use 65536-byte buffer to match JCIFS max ReadAndX payload,
                // reducing SMB round trips ~16x vs the default 8192-byte copy.
                byte[] buf = new byte[65536];
                int n;
                while ((n = fis.read(buf)) != -1)
                {
                    zipOut.write(buf, 0, n);
                }
            }
            zipOut.closeEntry();
        }
        else
        {
            zipOut.closeEntry();
            // JCIFS doFindFirstNext requires the URL to end with '/'.
            // Reconstruct with the same auth so JCIFS reuses the existing
            // transport/session from its pool instead of re-authenticating.
            String path = file.getCanonicalPath();
            SmbFile dir = path.endsWith("/") ? file : new SmbFile(path + "/", auth);
            SmbFile[] children = dir.listFiles();
            if (children != null)
            {
                for (SmbFile child : children)
                {
                    addSmbFileToZipArchive(zipOut, child, cleanBase + "/" + child.getName(), auth);
                }
            }
        }
    }

    private static SmbFile createSmbFile(String remotePath, NtlmPasswordAuthentication auth)
        throws MalformedURLException
    {
        SmbFile smbFile;
        if (auth != null)
        {
            smbFile = new SmbFile(remotePath, auth);
        }
        else
        {
            smbFile = new SmbFile(remotePath);
        }
        return smbFile;
    }

    private static String uniformRemotePath(String remotePath)
    {
        remotePath = remotePath.replace("\\", "/");
        if (remotePath.startsWith("smb:/") && !remotePath.startsWith("smb://"))
        {
            remotePath = "smb://" + remotePath.substring(5); // Replacing "smb:/" with "smb://"
        }
        else if (remotePath.startsWith("//"))
        {
            remotePath = "smb://" + remotePath.substring(2); // Converting UNC path to SMB URL
        }

        // Ensure the path ends with a slash
        if (!remotePath.endsWith("/"))
        {
            remotePath += "/";
        }
        return remotePath;
    }

    private static String decryptPassword(String encryptedPassword)
    {
        if (encryptedPassword == null || encryptedPassword.isEmpty())
        {
            return "";
        }
        try
        {
            return PacCryptor.decryptAes(encryptedPassword);
        }
        catch (CryptoException | RuntimeException e)
        {
            return encryptedPassword;
        }
    }

    private static void runProcess(String... command) throws IOException, InterruptedException
    {
        Process process = new ProcessBuilder(command)
            .redirectErrorStream(true)
            .start();
        process.waitFor();
    }

    private static char findFreeDriveLetter() throws ServiceException
    {
        Set<String> used = new HashSet<>();
        for (File root : File.listRoots())
        {
            String p = root.getAbsolutePath();
            if (!p.isEmpty()) { used.add(p.substring(0, 1).toUpperCase()); }
        }
        for (char c = 'Z'; c >= 'D'; c--)
        {
            if (!used.contains(String.valueOf(c))) { return c; }
        }
        throw new ServiceException("No free drive letter available for network mapping");
    }

    private static void mapNetworkDrive(char letter, String uncShare, String username, String plainPassword)
        throws IOException, InterruptedException
    {
        List<String> cmd = new ArrayList<>(Arrays.asList("net", "use", letter + ":", uncShare));
        if (username != null && !username.isEmpty())
        {
            cmd.add(plainPassword != null ? plainPassword : "");
            cmd.add("/user:" + username);
        }
        cmd.add("/persistent:no");
        Process process = new ProcessBuilder(cmd)
            .redirectErrorStream(true)
            .start();
        int exitCode = process.waitFor();
        if (exitCode != 0)
        {
            throw new IOException("net use failed with exit code " + exitCode + " mapping " + letter + ": to " + uncShare);
        }
    }

    private static void unmapNetworkDrive(char letter)
    {
        try { runProcess("net", "use", letter + ":", "/delete", "/yes"); } catch (Exception ignored) {}
    }

    // Returns [server, share, driveSubPath] where driveSubPath is like "\subdir" or "".
    // remotePath must already be uniformed (smb://server/share/sub/).
    private static String[] parseSmbUrlComponents(String remotePath)
    {
        String suffix = remotePath.substring("smb://".length());
        String[] parts = suffix.split("/");
        String server = parts[0];
        String share = parts.length > 1 ? parts[1] : "";
        StringBuilder sub = new StringBuilder();
        for (int i = 2; i < parts.length; i++)
        {
            if (!parts[i].isEmpty()) { sub.append("\\").append(parts[i]); }
        }
        return new String[]{ server, share, sub.toString() };
    }

    private static NtlmPasswordAuthentication getNtlmPasswordAuthentication(String username, String encryptedPassword)
        throws ServiceException
    {
        if ((username == null || username.isEmpty()) && (encryptedPassword == null || encryptedPassword.isEmpty()))
        {
            return null;
        }

        String decryptedPassword = "";

        // Decrypt the AES-encrypted password, fall back to plain text if decryption fails
        try
        {
            if (encryptedPassword != null && !encryptedPassword.isEmpty())
            {
                decryptedPassword = PacCryptor.decryptAes(encryptedPassword);
            }
        }
        catch (CryptoException | RuntimeException e)
        {
            decryptedPassword = encryptedPassword;
        }

        // Parse domain prefix from username (e.g. "DOMAIN\\user" or "domain/user")
        String domain = "";
        String user = username != null ? username : "";
        int backslash = user.indexOf('\\');
        if (backslash > 0)
        {
            domain = user.substring(0, backslash);
            user = user.substring(backslash + 1);
        }

        return new NtlmPasswordAuthentication(domain, user, decryptedPassword);
    }

    @Override
    public String getName()
    {
        return _name;
    }

    @Override
    public void initialize()
        throws ServiceException
    {
        //        _jcifsService.initialize();
    }

    @Override
    public void terminate()
        throws ServiceException
    {
        //        _jcifsService.terminate();
    }

    @Override
    public void testConnection()
        throws ServiceException
    {
        //        _jcifsService.testConnection();
    }

    @Override
    public boolean isConnected()
    {
        return true;//_jcifsService.isConnected();
    }

    @Override
    public boolean isFolderExists(String remotePath, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                SmbFile smbFile = createSmbFile(remotePath, auth);
                return smbFile.exists() && smbFile.isDirectory();
            }
            catch (IOException ignored) {}

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                Path drivePath = Paths.get(driveLetter + ":" + driveSubPath);
                return Files.exists(drivePath) && Files.isDirectory(drivePath);
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                unmapNetworkDrive(driveLetter);
            }
        }
        else
        {
            Path localPath = Paths.get(remotePath);
            return Files.exists(localPath) && Files.isDirectory(localPath);
        }
    }

    @Override
    public void createFolder(String remotePath, String username, String encryptedPassword)
        throws ServiceException
    {
        remotePath = uniformRemotePath(remotePath);

        if (remotePath.startsWith("smb://"))
        {
            // Primary: JCIFS direct SMB
            try
            {
                NtlmPasswordAuthentication auth = getNtlmPasswordAuthentication(username, encryptedPassword);
                SmbFile smbFile = createSmbFile(remotePath, auth);
                if (!smbFile.exists()) { smbFile.mkdirs(); }
                return;
            }
            catch (IOException ignored) {}

            // Fallback: net use drive mapping
            String[] comps = parseSmbUrlComponents(remotePath);
            String uncShare = "\\\\" + comps[0] + "\\" + comps[1];
            String driveSubPath = comps[2];
            String plainPassword = decryptPassword(encryptedPassword);
            char driveLetter = findFreeDriveLetter();
            try
            {
                mapNetworkDrive(driveLetter, uncShare, username, plainPassword);
                Path drivePath = Paths.get(driveLetter + ":" + driveSubPath);
                if (!Files.exists(drivePath))
                {
                    Files.createDirectories(drivePath);
                }
            }
            catch (IOException | InterruptedException e)
            {
                Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
                throw new ServiceException(exceptionRootCause.getMessage());
            }
            finally
            {
                unmapNetworkDrive(driveLetter);
            }
            return;
        }

        try
        {
            Path localPath = Paths.get(remotePath);
            if (!Files.exists(localPath))
            {
                Files.createDirectories(localPath);
            }
        }
        catch (IOException e)
        {
            Throwable exceptionRootCause = TiUtils.getExceptionRootCause(e);
            throw new ServiceException(exceptionRootCause.getMessage());
        }
    }
}
