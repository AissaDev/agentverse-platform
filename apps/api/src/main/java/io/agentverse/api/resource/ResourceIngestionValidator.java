package io.agentverse.api.resource;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

final class ResourceIngestionValidator {
    private static final Set<String> RESOURCE_TYPES = Set.of("A2A_AGENT", "MCP_SERVER", "OPENAPI_API");
    private static final int MAX_CAPABILITIES = 100;

    ResourceRecord validate(ResourceRecord input) {
        if (input == null) {
            throw new IllegalArgumentException("resource body is required");
        }

        String id = required(input.id(), "id", 36);
        try {
            UUID.fromString(id);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("id must be a UUID");
        }

        String slug = required(input.slug(), "slug", 120).toLowerCase(Locale.ROOT);
        if (!slug.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException("slug must contain lowercase letters, numbers, and single hyphens");
        }

        String name = required(input.name(), "name", 200);
        String description = optional(input.description(), 4000, "description");
        String resourceType = required(input.resourceType(), "resourceType", 40).toUpperCase(Locale.ROOT);
        String protocol = required(input.protocol(), "protocol", 40).toUpperCase(Locale.ROOT);
        if (!RESOURCE_TYPES.contains(resourceType)) {
            throw new IllegalArgumentException("resourceType is not supported");
        }
        String expectedProtocol = switch (resourceType) {
            case "A2A_AGENT" -> "A2A";
            case "MCP_SERVER" -> "MCP";
            case "OPENAPI_API" -> "OPENAPI";
            default -> throw new IllegalArgumentException("resourceType is not supported");
        };
        if (!expectedProtocol.equals(protocol)) {
            throw new IllegalArgumentException("protocol does not match resourceType");
        }

        String provider = input.provider() == null || input.provider().isBlank()
                ? "UNKNOWN"
                : required(input.provider(), "provider", 200);

        String homepageUrl = optionalUrl(input.homepageUrl(), "homepageUrl");
        String endpointUrl = optionalUrl(input.endpointUrl(), "endpointUrl");
        String sourceUrl = requiredUrl(input.sourceUrl(), "sourceUrl");

        List<String> capabilities = input.capabilities() == null ? List.of() : input.capabilities();
        if (capabilities.size() > MAX_CAPABILITIES) {
            throw new IllegalArgumentException("capabilities cannot contain more than " + MAX_CAPABILITIES + " items");
        }
        for (String capability : capabilities) {
            if (capability == null || capability.isBlank() || capability.length() > 160 || capability.contains("|")) {
                throw new IllegalArgumentException("each capability must be non-empty, at most 160 characters, and cannot contain '|'");
            }
        }

        // The ingestion pipeline only records discoveries. Verification is a separate, evidence-backed process.
        return new ResourceRecord(
                id,
                slug,
                name,
                description,
                resourceType,
                provider,
                protocol,
                homepageUrl,
                endpointUrl,
                sourceUrl,
                List.copyOf(capabilities),
                "DISCOVERED"
        );
    }

    private String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(field + " cannot exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    private String optional(String value, int maxLength, String field) {
        if (value == null) {
            return "";
        }
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(field + " cannot exceed " + maxLength + " characters");
        }
        return value.trim();
    }

    private String requiredUrl(String value, String field) {
        return validateUrl(required(value, field, 2048), field);
    }

    private String optionalUrl(String value, String field) {
        return value == null || value.isBlank() ? null : validateUrl(required(value, field, 2048), field);
    }

    private String validateUrl(String value, String field) {
        final URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException(field + " must be a valid URL");
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                || host == null || uri.getRawUserInfo() != null\n                || (uri.getPort() != -1 && (uri.getPort() < 1 || uri.getPort() > 65535))) {
            throw new IllegalArgumentException(field + " must be an HTTP(S) URL with a host and no embedded credentials");
        }

        String normalizedHost = host.replace("[", "").replace("]", "").toLowerCase(Locale.ROOT);
        if (normalizedHost.equals("localhost")
                || normalizedHost.endsWith(".localhost")
                || normalizedHost.endsWith(".local")
                || normalizedHost.endsWith(".internal")) {
            throw new IllegalArgumentException(field + " cannot target a local host");
        }

        if (normalizedHost.contains(":") || normalizedHost.matches("[0-9.]+")) {
            rejectNonPublicIp(normalizedHost, field);
        }
        return uri.toASCIIString();
    }

    private void rejectNonPublicIp(String host, String field) {
        try {
            byte[] address = InetAddress.getByName(host).getAddress();
            if (address.length == 4) {
                int first = Byte.toUnsignedInt(address[0]);
                int second = Byte.toUnsignedInt(address[1]);
                int third = Byte.toUnsignedInt(address[2]);
                boolean nonPublic = first == 0 || first == 10 || first == 127 || first >= 224
                        || (first == 169 && second == 254)
                        || (first == 172 && second >= 16 && second <= 31)
                        || (first == 192 && (second == 168 || second == 0 || second == 2))
                        || (first == 100 && second >= 64 && second <= 127)
                        || (first == 198 && (second == 18 || second == 19 || second == 51))
                        || (first == 203 && second == 0 && third == 113);
                if (nonPublic) {
                    throw new IllegalArgumentException(field + " cannot target a non-public IP address");
                }
            } else {
                boolean uniqueLocal = (address[0] & 0xFE) == 0xFC;
                boolean documentation = Byte.toUnsignedInt(address[0]) == 0x20
                        && Byte.toUnsignedInt(address[1]) == 0x01
                        && Byte.toUnsignedInt(address[2]) == 0x0D
                        && Byte.toUnsignedInt(address[3]) == 0xB8;
                InetAddress parsed = InetAddress.getByAddress(address);
                if (parsed.isAnyLocalAddress() || parsed.isLoopbackAddress() || parsed.isLinkLocalAddress()
                        || parsed.isSiteLocalAddress() || parsed.isMulticastAddress() || uniqueLocal || documentation) {
                    throw new IllegalArgumentException(field + " cannot target a non-public IP address");
                }
            }
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException(field + " contains an invalid IP address");
        }
    }
}
