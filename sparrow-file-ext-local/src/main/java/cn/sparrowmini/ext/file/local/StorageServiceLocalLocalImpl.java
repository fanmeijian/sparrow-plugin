package cn.sparrowmini.ext.file.local;


import cn.sparrowmini.file.exception.StorageException;
import cn.sparrowmini.file.exception.StorageFileNotFoundException;
import cn.sparrowmini.file.service.StorageService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.stream.Stream;

/**
 * 本地磁盘链接
 */

@Qualifier("LOCAL")
@Component
public class StorageServiceLocalLocalImpl implements StorageServiceLocal, StorageService {
    private final Path rootLocation;
    private final String rootDir = System.getProperty("user.dir");
    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

    public StorageServiceLocalLocalImpl() {
        this.rootLocation = Paths.get(System.getProperty("user.dir"));
    }

    @Override
    public String store(MultipartFile file) {

        String filename = StringUtils.cleanPath(file.getOriginalFilename());
        return store(file, filename);
    }

    @Override
    public Stream<Path> loadAll() {
        try {
            return Files.walk(this.rootLocation, 1).filter(path -> !path.equals(this.rootLocation))
                    .map(this.rootLocation::relativize);
        } catch (IOException e) {
            throw new StorageException("Failed to read stored files", e);
        }

    }

    @Override
    public Path load(String filename) {
        return Paths.get(this.rootDir + filename);
    }

    public byte[] getFileByte(String filename) {
        Path path = Paths.get(this.rootDir).resolve(filename);
        try {
            return this.getClass().getResourceAsStream(path.toString()).readAllBytes();
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public Resource loadAsResource(String filename) {
        try {
            Path file = load(filename);
            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() || resource.isReadable()) {
                return resource;
            } else {
                throw new StorageFileNotFoundException("Could not read file: " + filename);
            }
        } catch (MalformedURLException e) {
            throw new StorageFileNotFoundException("Could not read file: " + filename, e);

        }

    }

    @Override
    public void deleteAll() {
        FileSystemUtils.deleteRecursively(rootLocation.toFile());
    }

    @Override
    public String getDownloadUrl(String id) {
        return null;
    }

//    @Override
    public byte[] download(Object params) {
        return this.getFileByte((String) params);
    }

//    @Override
    public String upload(MultipartFile file) {
        return "";
    }

//    @Override
    public void remove(Object params) {

    }

//    @Override
    public void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            throw new StorageException("Could not initialize storage", e);
        }
    }

//    @Override
    public String store(MultipartFile file, String fileName) {

        try {
            if (file.isEmpty()) {
                throw new StorageException("Failed to store empty file " + fileName);
            }
            if (fileName.contains("..")) {
                // This is a security check
                throw new StorageException(
                        "Cannot store file with relative path outside current directory " + fileName);
            }
            try (InputStream inputStream = file.getInputStream()) {
                byte[] data = inputStream.readAllBytes();
                byte[] hash = MessageDigest.getInstance("MD5").digest(data);
                String checksum = new BigInteger(1, hash).toString(16);
                Path filePath = this.getFilePath(checksum);
//                Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
                Files.write(filePath, data);

                return filePath.toString().replace(this.rootDir,"");
            }
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new StorageException("Failed to store file " + fileName, e);
        }

    }

    @Override
    public String store(InputStream file, String fileName) {
        try {
            Files.copy(file, this.rootLocation.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        return this.rootLocation.toUri().toString();
    }

    private Path getFilePath(String fileName) {
        String[] d = sdf.format(new Date()).split("-");
        try {
            Files.createDirectories(Paths.get(this.rootDir, d));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return Paths.get(this.rootDir, d).resolve(fileName);
    }
}
