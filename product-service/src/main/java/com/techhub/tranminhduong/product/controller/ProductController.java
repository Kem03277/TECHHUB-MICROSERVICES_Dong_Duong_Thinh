package com.techhub.tranminhduong.product.controller;

import com.techhub.tranminhduong.product.entity.Product;
import com.techhub.tranminhduong.product.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private static final Logger log = LoggerFactory.getLogger(ProductController.class);
    private final ProductService productService;
    private final String instanceId;

    public ProductController(ProductService productService) {
        this.productService = productService;
        this.instanceId = resolveInstanceId();
    }

    private String resolveInstanceId() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "unknown-instance";
        }
    }

    @GetMapping
    public List<Product> getAllProducts() {
        log.info("[instanceId={}] Handled GET /api/products", instanceId);
        return productService.getAllProducts();
    }

    @GetMapping("/{id}")
    public Product getProductById(@PathVariable Long id) {
        log.info("[instanceId={}] Handled GET /api/products/{}", instanceId, id);
        return productService.getProductById(id);
    }

    @PutMapping("/{id}/stock/decrease")
    public Product decreaseStock(@PathVariable Long id, @RequestParam int quantity) {
        log.info("[instanceId={}] Handled PUT /api/products/{}/stock/decrease?quantity={}", instanceId, id, quantity);
        return productService.decreaseStock(id, quantity);
    }

    @PutMapping("/{id}/price")
    public Product updatePrice(@PathVariable Long id, @RequestParam BigDecimal price) {
        log.info("[instanceId={}] Handled PUT /api/products/{}/price?price={}", instanceId, id, price);
        return productService.updatePrice(id, price);
    }
}
