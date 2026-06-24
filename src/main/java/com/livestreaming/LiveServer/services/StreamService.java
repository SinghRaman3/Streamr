package com.livestreaming.LiveServer.services;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.util.Set;

@Service
public class StreamService {
    private final CacheService cacheService;
    private Process ffmpegProcess;
    private static final String HLS_OUTPUT_DIR = "stream-output";
    private static final int RTMP_PORT = 1935;

    private String currentSessionId;

    private RedisTemplate<String, byte[]> redisTemplate;

    @Autowired
    public StreamService(RedisTemplate<String, byte[]> redisTemplate, CacheService cacheService) {
        this.redisTemplate = redisTemplate;
        this.cacheService = cacheService;
    }

    public void startStream() throws Exception{
        currentSessionId = String.valueOf(System.currentTimeMillis());

        File outputDir = new File(HLS_OUTPUT_DIR);
        if (outputDir.exists()) {
            for (File file : outputDir.listFiles()) {
                file.delete();
            }
        }

        Path outputPath = Paths.get(HLS_OUTPUT_DIR);
        Files.createDirectories(outputPath);

        /**FFMPEG commands
         * -i: input (RTMP)
         * -c:v copy : don't re-encode video, just copy
         * -c:a copy : don't re-encode audio, just copy
         * -f hls : output formal is HLS
         * -hls_time 2 : each chunk is 2 seconds
         * -hls_list_size : keep last 5 chunks in playlist
         * -hls_flags delete_segments : delete old chunks to save disk
         */
        ProcessBuilder builder = new ProcessBuilder(
                "ffmpeg",
                "-listen", "1",
                "-i", "rtmp://0.0.0.0:" + RTMP_PORT + "/live/stream",
                "-c:v", "libx264",
                "-preset", "veryfast",
                "-b:v", "2500k",
                "-maxrate", "2500k",
                "-bufsize", "5000k",
                "-c:a", "aac",
                "-b:a", "128k",
                "-ar", "44100",
                "-f", "hls",
                "-hls_time", "2",
                "-hls_list_size", "5",
                "-hls_flags", "delete_segments",
                HLS_OUTPUT_DIR + "/stream.m3u8"
        );

        builder.redirectErrorStream(true);
        builder.inheritIO();

        ffmpegProcess = builder.start();
        System.out.println("FFMPEG process started. Waiting for encoder on port 1935");
    }

    public boolean isRunning() {
        return ffmpegProcess != null && ffmpegProcess.isAlive();
    }

    @PreDestroy
    public void stopStream(){
        if(ffmpegProcess != null && ffmpegProcess.isAlive()){
//            ffmpegProcess.destroyForcibly();
            ffmpegProcess.destroy();
            System.out.println("FFMPEG process stopped");
        }

//        // Clear stale cache when stream ends
//        Set<String> keys = redisTemplate.keys("stream:*");
//        if (keys != null && !keys.isEmpty()) {
//            redisTemplate.delete(keys);
//            System.out.println("Stream cache cleared");
//        }

        if(currentSessionId != null){
            cacheService.clearSessionCache(currentSessionId);
            currentSessionId = null;
        }
    }

    public String getCurrentSessionId(){
        return currentSessionId;
    }
}
