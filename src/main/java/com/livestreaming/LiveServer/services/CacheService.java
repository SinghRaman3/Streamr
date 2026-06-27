package com.livestreaming.LiveServer.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

@Service
public class CacheService {
    private static final Logger log = LoggerFactory.getLogger(CacheService.class);
    private RedisTemplate<String, byte[]> redisTemplate;

    @Autowired
    public CacheService(RedisTemplate<String, byte[]> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private static final String HLS_OUTPUT_DIR = "stream-output";

    //.m3u8 expires every 2 seconds - matches FFMPEG chuck interval
    private static final long PLAYLIST_TTL_SECONDS = 2;

    //.ts file is cached for 1 hour
    private static final long CHUNK_TTL_SECONDS = 3600;

    /**
     * Fetch file from redis (also add if not present)
     * @param filename Name of file (.ts) requested
     * @param sessionId Current stream session id
     * @return File bytes
     * @throws Exception
     */
    public byte[] getFile(String filename, String sessionId) throws Exception {
        String cacheKey = "stream:" + sessionId + filename;
        log.debug("Cache key: {}", cacheKey);
        
        //check cache
        byte[] cacheValue = redisTemplate.opsForValue().get(cacheKey);
        if (cacheValue != null) {
            log.debug("Cache exists. Value: {}", cacheValue);
            return cacheValue;
        }

        log.debug("Cache miss. Key: {}", cacheKey);
        Path filePath = Paths.get(HLS_OUTPUT_DIR).resolve(filename);
        log.debug("Looking for file: {}", filePath.toAbsolutePath());

        if (!Files.exists(filePath)){
            log.warn("File does not exist: {}", filePath.toAbsolutePath());
            return null;
        }
        log.debug("File exists: {}", Files.exists(filePath));
        log.info("Serving file: {} | SessionId: {}", filename, sessionId);

        byte[] fileBytes = Files.readAllBytes(filePath);

        // Cache with appropriate TTL
        long ttl = filename.endsWith(".m3u8") ? PLAYLIST_TTL_SECONDS : CHUNK_TTL_SECONDS;

        redisTemplate.opsForValue().set(cacheKey, fileBytes, ttl, TimeUnit.SECONDS);
        return fileBytes;
    }

    public void clearSessionCache(String sessionId) {
        ScanOptions options = ScanOptions.scanOptions()
                .match("stream:" + sessionId + ":*" )
                .count(100)
                .build() ;

        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while(cursor.hasNext()) {
                redisTemplate.delete(cursor.next());
            }
        }
        log.debug("Cache cleared for session: {}", sessionId);
    }
}
