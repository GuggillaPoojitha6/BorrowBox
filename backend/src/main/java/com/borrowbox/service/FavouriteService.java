package com.borrowbox.service;

import com.borrowbox.dto.ProductDtos;
import com.borrowbox.entity.Favourite;
import com.borrowbox.entity.Product;
import com.borrowbox.entity.User;
import com.borrowbox.enums.ProductStatus;
import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.FavouriteRepository;
import com.borrowbox.repository.ProductRepository;
import com.borrowbox.repository.UserRepository;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FavouriteService {

    private final FavouriteRepository favouriteRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final DtoMapper dtoMapper;

    public FavouriteService(
            FavouriteRepository favouriteRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            DtoMapper dtoMapper) {
        this.favouriteRepository = favouriteRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public void addFavourite(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (favouriteRepository.existsByUserUserIdAndProductProductId(userId, productId)) {
            return;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (product.getStatus() == ProductStatus.REMOVED) {
            throw new BadRequestException("Cannot favourite a removed product");
        }
        Favourite favourite = new Favourite();
        favourite.setUser(user);
        favourite.setProduct(product);
        favouriteRepository.save(favourite);
    }

    @Transactional
    public void removeFavourite(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        favouriteRepository.deleteByUserUserIdAndProductProductId(userId, productId);
    }

    @Transactional(readOnly = true)
    public List<ProductDtos.ProductDto> getMyFavourites() {
        Long userId = SecurityUtils.getCurrentUserId();
        return favouriteRepository.findByUserUserIdOrderByCreatedAtDesc(userId).stream()
                .map(Favourite::getProduct)
                .filter(p -> p.getStatus() != ProductStatus.REMOVED)
                .map(p -> dtoMapper.toProductDto(p, true))
                .toList();
    }
}
