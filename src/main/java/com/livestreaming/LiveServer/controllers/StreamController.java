package com.livestreaming.LiveServer.controllers;

import com.livestreaming.LiveServer.services.CacheService;
import com.livestreaming.LiveServer.services.StreamService;
import org.springframework.core.io.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
@RequestMapping("/stream")
public class StreamController {
    private final CacheService cacheService;
    private StreamService streamService;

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
            streamService.startStream();
            return ResponseEntity.ok("Stream is started. Point to rtmp://localhost:1935/live/stream");
        } catch(Exception e){
            return ResponseEntity.internalServerError().body("Failed to start steam. " + e.getMessage());
        }
    }

    @PostMapping("/stop")
    public ResponseEntity<String> stopStream() {
        streamService.stopStream();
        return ResponseEntity.ok("Stream stopped");
    }

    @GetMapping("/{filename:.+}")
    public ResponseEntity<byte[]> serveFile(@PathVariable String filename) {
        try {
            String sessionId = streamService.getCurrentSessionId();
            System.out.println("Serving file: " + filename + " | SessionId: " + sessionId);
            if(sessionId == null) {
                return ResponseEntity.status(404).body("Stream is not live".getBytes());
            }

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
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/status")
    public ResponseEntity<String> status() {
        return ResponseEntity.ok().body(streamService.isRunning() ? "Stream running" : "Stream not running");
    }
}
