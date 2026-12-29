package com.corretoria.mapper;

import com.corretoria.entity.Listing;
import com.corretoria.entity.ListingPhoto;
import com.corretoria.vo.v1.response.ListingSummaryResponse;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Resumo do anúncio, compartilhado por favoritos, negociações e denúncias. */
@Mapper
public interface ListingSummaryMapper {

    @Mapping(target = "coverPhotoUrl", expression = "java(coverPhotoUrl(listing, photoBaseUrl))")
    ListingSummaryResponse toListingSummary(Listing listing, @Context String photoBaseUrl);

    /** URL da capa, ou nada quando o anúncio ainda não tem foto. */
    default String coverPhotoUrl(Listing listing, String photoBaseUrl) {
        return listing.getPhotos().stream()
                .filter(ListingPhoto::isCover)
                .findFirst()
                .map(cover -> photoBaseUrl + "/" + cover.getStorageKey())
                .orElse(null);
    }
}
