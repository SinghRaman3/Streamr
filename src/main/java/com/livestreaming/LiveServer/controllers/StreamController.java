package com.livestreaming.LiveServer.controllers;

import com.livestreaming.LiveServer.services.CacheService;
import com.livestreaming.LiveServer.services.StreamService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/stream")
public class StreamController {
    private final CacheService cacheService;
    private StreamService streamService;

    private static final Logger log = LoggerFactory.getLogger(StreamController.class);

    @Autowired
    public StreamController(StreamService streamService, CacheService cacheService) {
        this.streamService = streamService;
        this.cacheService = cacheService;
    }

    @PostMapping("/start")
    public ResponseEntity<String> startStream() {
        try{
            if(streamService.isRunning()) {
                return ResponseEntity.badRequest().body("Stream is already running");
            }
            log.info("Stream start requested");
            streamService.startStream();
            return ResponseEntity.ok("Stream is started. Point to rtmp://localhost:1935/live/stream");
        } catch(Exception e){
            log.error("Failed to start stream", e);
            return ResponseEntity.internalServerError().body("Failed to start steam. " + e.getMessage());
        }
    }

    @PostMapping("/stop")
    public ResponseEntity<String> stopStream() {
        log.info("Stream stop requested.");
        streamService.stopStream();
        return ResponseEntity.ok("Stream stopped");
    }

    @GetMapping("/{filename:.+}")
    public ResponseEntity<byte[]> serveFile(@PathVariable String filename) {
        try {
            String sessionId = streamService.getCurrentSessionId();
            if(sessionId == null) {
                return ResponseEntity.status(404).body("Stream is not live".getBytes());
            }

            log.info("File requested. File name: {}", filename);
            byte[] fileBytes = cacheService.getFile(filename, sessionId);
            if(fileBytes == null) {
                return ResponseEntity.notFound().build();
            }

            String contentType = filename.endsWith(".m3u8") ? "application/vnd.apple.mpegurl" : "video/MP2T";

            return ResponseEntity.ok()
                    .header(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*")
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(fileBytes);
        } catch (Exception e) {
            log.error("Failed to serve file. Filename: {}", filename, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/status")
    public ResponseEntity<String> status() {
        return ResponseEntity.ok().body(streamService.isRunning() ? "Stream running" : "Stream not running");
    }
}
