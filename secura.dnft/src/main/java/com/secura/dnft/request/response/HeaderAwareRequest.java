package com.secura.dnft.request.response;

public interface HeaderAwareRequest {
    GenericHeader getGenericHeader();
    void setGenericHeader(GenericHeader genericHeader);
}