package cn.sparrowmini.ext.file.local;

import cn.sparrowmini.file.service.StorageService;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.stream.Stream;

public interface StorageServiceLocal {

	void init();

	String store(MultipartFile file, String fileName);
	
	String store(MultipartFile file);
	
	String store(InputStream file, String fileName);

	Stream<Path> loadAll();

	Path load(String filename);

	Resource loadAsResource(String filename);

	void deleteAll();

	String getDownloadUrl(String id);
}
