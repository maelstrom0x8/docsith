package com.aeros.docsith.service;

import java.util.List;
import java.util.Map;

import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import org.jboss.resteasy.reactive.RestQuery;

import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

@RegisterRestClient
@Path("/parse/imageurl")
public interface OCRSpaceService {

    @POST
    OCRResponse ParseImage(@RestQuery Map<String, String> params);

    record OCRResponse(
            List<ParsedResult> ParsedResults,
            int OCRExitCode,
            boolean IsErroredOnProcessing,
            String ErrorMessage,
            String ErrorDetails,
            String ProcessingTimeInMilliseconds) {
    }

    record ParsedResult(
            String ParsedText,
            String ErrorMessage,
            String ErrorDetails,
            int FileParseExitCode) {
    }
}
