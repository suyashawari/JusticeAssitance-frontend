package com.justiceassist.utils;

import com.drew.imaging.ImageMetadataReader;
import com.drew.imaging.ImageProcessingException;
import com.drew.metadata.Directory;
import com.drew.metadata.Metadata;
import com.drew.metadata.Tag;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.List;
import java.util.ArrayList;

@Component
public class ForensicTools {

    private static final Logger logger = LoggerFactory.getLogger(ForensicTools.class);
    private static final Pattern IP_PATTERN = Pattern.compile(
        "\\b(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\b"
    );
    private static final Pattern URL_PATTERN = Pattern.compile(
        "(https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)"
    );

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public ForensicTools() {
        this.restClient = RestClient.create();
        this.objectMapper = new ObjectMapper();
    }

    // Extract metadata from images using Metadata-Extractor
    public Map<String, String> extractImageMetadata(String imagePath) {
        Map<String, String> metadataMap = new HashMap<>();
        try {
            File imageFile = new File(imagePath);
            if (!imageFile.exists()) {
                logger.warn("Image file not found for metadata extraction: {}", imagePath);
                return metadataMap;
            }

            Metadata metadata = ImageMetadataReader.readMetadata(imageFile);
            for (Directory directory : metadata.getDirectories()) {
                for (Tag tag : directory.getTags()) {
                    metadataMap.put(directory.getName() + ":" + tag.getTagName(), tag.getDescription());
                }
            }
            logger.info("Extracted {} metadata tags from {}", metadataMap.size(), imagePath);
        } catch (ImageProcessingException | IOException e) {
            logger.error("Failed to extract metadata from {}: {}", imagePath, e.getMessage());
        }
        return metadataMap;
    }

    // Look up IP address information using ip-api.com
    public Map<String, Object> lookupIP(String ipAddress) {
        Map<String, Object> result = new HashMap<>();
        result.put("ip", ipAddress);

        try {
            // First, try DNS reverse lookup
            InetAddress address = InetAddress.getByName(ipAddress);
            result.put("hostname", address.getHostName());
            result.put("canonical_hostname", address.getCanonicalHostName());

            // Call external IP API for geo information
            String response = restClient.get()
                .uri("http://ip-api.com/json/" + ipAddress)
                .retrieve()
                .body(String.class);

            if (response != null) {
                JsonNode json = objectMapper.readTree(response);
                if ("success".equals(json.get("status").asText())) {
                    result.put("country", json.get("country").asText());
                    result.put("region", json.get("regionName").asText());
                    result.put("city", json.get("city").asText());
                    result.put("isp", json.get("isp").asText());
                    result.put("org", json.get("org").asText());
                    result.put("lat", json.get("lat").asDouble());
                    result.put("lon", json.get("lon").asDouble());
                }
            }
        } catch (Exception e) {
            logger.error("IP lookup failed for {}: {}", ipAddress, e.getMessage());
            result.put("error", e.getMessage());
        }

        return result;
    }

    // Inspect URL for redirects, headers, and potential threats
    public Map<String, Object> inspectURL(String urlString) {
        Map<String, Object> result = new HashMap<>();
        result.put("url", urlString);

        try {
            URL url = new URI(urlString).toURL();
            result.put("host", url.getHost());
            result.put("protocol", url.getProtocol());
            result.put("port", url.getPort() == -1 ? url.getDefaultPort() : url.getPort());
            result.put("path", url.getPath());

            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("HEAD");
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setRequestProperty("User-Agent", "JusticeAssist Security Scanner/1.0");

            int responseCode = connection.getResponseCode();
            result.put("status_code", responseCode);
            result.put("status_message", connection.getResponseMessage());

            // Check for redirects
            List<String> redirectChain = new ArrayList<>();
            if (responseCode >= 300 && responseCode < 400) {
                String redirectUrl = connection.getHeaderField("Location");
                result.put("redirects_to", redirectUrl);
                redirectChain.add(redirectUrl);
            }
            result.put("redirect_chain", redirectChain);

            // Get response headers
            Map<String, String> headers = new HashMap<>();
            connection.getHeaderFields().forEach((key, values) -> {
                if (key != null && !values.isEmpty()) {
                    headers.put(key, String.join(", ", values));
                }
            });
            result.put("headers", headers);

            // Security checks
            result.put("is_https", "https".equalsIgnoreCase(url.getProtocol()));
            result.put("has_hsts", headers.containsKey("Strict-Transport-Security"));

            connection.disconnect();
        } catch (Exception e) {
            logger.error("URL inspection failed for {}: {}", urlString, e.getMessage());
            result.put("error", e.getMessage());
            result.put("accessible", false);
        }

        return result;
    }

    // Extract IPs from text
    public List<String> extractIPsFromText(String text) {
        List<String> ips = new ArrayList<>();
        Matcher matcher = IP_PATTERN.matcher(text);
        while (matcher.find()) {
            String ip = matcher.group();
            if (!ips.contains(ip)) {
                ips.add(ip);
            }
        }
        return ips;
    }

    // Extract URLs from text
    public List<String> extractURLsFromText(String text) {
        List<String> urls = new ArrayList<>();
        Matcher matcher = URL_PATTERN.matcher(text);
        while (matcher.find()) {
            String url = matcher.group(1);
            if (!urls.contains(url)) {
                urls.add(url);
            }
        }
        return urls;
    }

    // Perform batch IP lookup
    public List<Map<String, Object>> lookupMultipleIPs(List<String> ips) {
        List<Map<String, Object>> results = new ArrayList<>();
        for (String ip : ips) {
            results.add(lookupIP(ip));
            // Rate limiting - ip-api.com allows 45 requests per minute
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return results;
    }

    // Perform batch URL inspection
    public List<Map<String, Object>> inspectMultipleURLs(List<String> urls) {
        List<Map<String, Object>> results = new ArrayList<>();
        for (String url : urls) {
            results.add(inspectURL(url));
        }
        return results;
    }
}
