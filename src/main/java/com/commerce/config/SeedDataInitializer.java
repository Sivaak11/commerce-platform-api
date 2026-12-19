package com.commerce.config;

import com.commerce.domain.entity.Product;
import com.commerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@Profile("legacy-seed")
@RequiredArgsConstructor
public class SeedDataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    @Override
    public void run(String... args) {
        log.info("Initializing enterprise workwear catalog database with full dataset...");
        
        List<Product> list = new ArrayList<>();

        Product p0 = new Product();
        p0.setProductId("2337");
        p0.setInternalName("73256HHN");
        p0.setProductName("Helly Hansen Motala Hi Vis Reversible Jacket");
        p0.setBrandName("Helly Hansen Safety");
        p0.setPrimaryProductCategoryId("Outerwear");
        p0.setMediumImageUrl("https://images.unsplash.com/photo-1551028719-00167b16eac5?w=800&q=80");
        p0.setDescription("Helly Hansen Motala Hi Vis Reversible Jacket (73256HHN) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p0.setCreatedStamp(OffsetDateTime.now());
        list.add(p0);

        Product p1 = new Product();
        p1.setProductId("2359");
        p1.setInternalName("82408DGF");
        p1.setProductName("Dickies Gen Flex Youtility 28-Inch Lab Coats");
        p1.setBrandName("Dickies Genuine");
        p1.setPrimaryProductCategoryId("Outerwear");
        p1.setMediumImageUrl("https://images.unsplash.com/photo-1551028719-00167b16eac5?w=800&q=80");
        p1.setDescription("Dickies Gen Flex Youtility 28-Inch Lab Coats (82408DGF) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p1.setCreatedStamp(OffsetDateTime.now());
        list.add(p1);

        Product p2 = new Product();
        p2.setProductId("17223");
        p2.setInternalName("35610DNR");
        p2.setProductName("Danner Men's 4.5\" Mountain 503 Soft Toe Athletic Shoe");
        p2.setBrandName("Danner Footwear");
        p2.setPrimaryProductCategoryId("Footwear");
        p2.setMediumImageUrl("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800&q=80");
        p2.setDescription("Danner Men's 4.5\" Mountain 503 Soft Toe Athletic Shoe (35610DNR) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p2.setCreatedStamp(OffsetDateTime.now());
        list.add(p2);

        Product p3 = new Product();
        p3.setProductId("1002948");
        p3.setInternalName("E00742BAT");
        p3.setProductName("Bates Made In USA Women's High Gloss Durashocks Oxford Shoes");
        p3.setBrandName("Bates Footwear");
        p3.setPrimaryProductCategoryId("Footwear");
        p3.setMediumImageUrl("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800&q=80");
        p3.setDescription("Bates Made In USA Women's High Gloss Durashocks Oxford Shoes (E00742BAT) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p3.setCreatedStamp(OffsetDateTime.now());
        list.add(p3);

        Product p4 = new Product();
        p4.setProductId("57841548");
        p4.setInternalName("57841548");
        p4.setProductName("K195CAR - HENNA HEATHER - S");
        p4.setBrandName("ApexWear Industrial");
        p4.setPrimaryProductCategoryId("Apparel");
        p4.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p4.setDescription("K195CAR - HENNA HEATHER - S (57841548) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p4.setCreatedStamp(OffsetDateTime.now());
        list.add(p4);

        Product p5 = new Product();
        p5.setProductId("74000599");
        p5.setInternalName("74000599");
        p5.setProductName("HJ57BER - BLACK - 2XL");
        p5.setBrandName("ApexWear Industrial");
        p5.setPrimaryProductCategoryId("Apparel");
        p5.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p5.setDescription("HJ57BER - BLACK - 2XL (74000599) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p5.setCreatedStamp(OffsetDateTime.now());
        list.add(p5);

        Product p6 = new Product();
        p6.setProductId("24417");
        p6.setInternalName("10025002ARI");
        p6.setProductName("Men's Linesman Ridge 10\" GORE-TEX Insulated Composite Toe Work Boot");
        p6.setBrandName("ApexWear Industrial");
        p6.setPrimaryProductCategoryId("Footwear");
        p6.setMediumImageUrl("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800&q=80");
        p6.setDescription("Men's Linesman Ridge 10\" GORE-TEX Insulated Composite Toe Work Boot (10025002ARI) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p6.setCreatedStamp(OffsetDateTime.now());
        list.add(p6);

        Product p7 = new Product();
        p7.setProductId("24412");
        p7.setInternalName("10024505ARI");
        p7.setProductName("Ariat Rebar Watch Cap");
        p7.setBrandName("Ariat Rebar");
        p7.setPrimaryProductCategoryId("Accessories");
        p7.setMediumImageUrl("https://images.unsplash.com/photo-1576871337632-b9aef4c17ab9?w=800&q=80");
        p7.setDescription("Ariat Rebar Watch Cap (10024505ARI) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p7.setCreatedStamp(OffsetDateTime.now());
        list.add(p7);

        Product p8 = new Product();
        p8.setProductId("11104");
        p8.setInternalName("2880CHE");
        p8.setProductName("Cherokee Women's Pleated Scrub Top");
        p8.setBrandName("Cherokee Workwear");
        p8.setPrimaryProductCategoryId("Tops & Shirts");
        p8.setMediumImageUrl("https://images.unsplash.com/photo-1521572267360-ee0c2909d518?w=800&q=80");
        p8.setDescription("Cherokee Women's Pleated Scrub Top (2880CHE) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p8.setCreatedStamp(OffsetDateTime.now());
        list.add(p8);

        Product p9 = new Product();
        p9.setProductId("11105");
        p9.setInternalName("1301CHE");
        p9.setProductName("Cherokee Women's Button Front Warm-Up Cardigan");
        p9.setBrandName("Cherokee Workwear");
        p9.setPrimaryProductCategoryId("Outerwear");
        p9.setMediumImageUrl("https://images.unsplash.com/photo-1551028719-00167b16eac5?w=800&q=80");
        p9.setDescription("Cherokee Women's Button Front Warm-Up Cardigan (1301CHE) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p9.setCreatedStamp(OffsetDateTime.now());
        list.add(p9);

        Product p10 = new Product();
        p10.setProductId("51981176");
        p10.setInternalName("51981176");
        p10.setProductName("DK625DEE - CIEL - 2XL");
        p10.setBrandName("ApexWear Industrial");
        p10.setPrimaryProductCategoryId("Apparel");
        p10.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p10.setDescription("DK625DEE - CIEL - 2XL (51981176) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p10.setCreatedStamp(OffsetDateTime.now());
        list.add(p10);

        Product p11 = new Product();
        p11.setProductId("46448339");
        p11.setInternalName("46448339");
        p11.setProductName("V5209VBH - TEAL BLUE - 3XL");
        p11.setBrandName("ApexWear Industrial");
        p11.setPrimaryProductCategoryId("Apparel");
        p11.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p11.setDescription("V5209VBH - TEAL BLUE - 3XL (46448339) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p11.setCreatedStamp(OffsetDateTime.now());
        list.add(p11);

        Product p12 = new Product();
        p12.setProductId("73274286");
        p12.setInternalName("73274286");
        p12.setProductName("PL119SCC - TEAL - XS-P");
        p12.setBrandName("ApexWear Industrial");
        p12.setPrimaryProductCategoryId("Apparel");
        p12.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p12.setDescription("PL119SCC - TEAL - XS-P (73274286) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p12.setCreatedStamp(OffsetDateTime.now());
        list.add(p12);

        Product p13 = new Product();
        p13.setProductId("58635065");
        p13.setInternalName("58635065");
        p13.setProductName("CMI9000CAR - BLACK - 8");
        p13.setBrandName("ApexWear Industrial");
        p13.setPrimaryProductCategoryId("Apparel");
        p13.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p13.setDescription("CMI9000CAR - BLACK - 8 (58635065) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p13.setCreatedStamp(OffsetDateTime.now());
        list.add(p13);

        Product p14 = new Product();
        p14.setProductId("51981168");
        p14.setInternalName("51981168");
        p14.setProductName("DK625DEE - CIEL - XL");
        p14.setBrandName("ApexWear Industrial");
        p14.setPrimaryProductCategoryId("Apparel");
        p14.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p14.setDescription("DK625DEE - CIEL - XL (51981168) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p14.setCreatedStamp(OffsetDateTime.now());
        list.add(p14);

        Product p15 = new Product();
        p15.setProductId("60373322");
        p15.setInternalName("60373322");
        p15.setProductName("K87CAR - BONTANIC GREEN - S");
        p15.setBrandName("ApexWear Industrial");
        p15.setPrimaryProductCategoryId("Apparel");
        p15.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p15.setDescription("K87CAR - BONTANIC GREEN - S (60373322) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p15.setCreatedStamp(OffsetDateTime.now());
        list.add(p15);

        Product p16 = new Product();
        p16.setProductId("67932725");
        p16.setInternalName("67932725");
        p16.setProductName("WW602CWR - WINE - 3XL");
        p16.setBrandName("ApexWear Industrial");
        p16.setPrimaryProductCategoryId("Apparel");
        p16.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p16.setDescription("WW602CWR - WINE - 3XL (67932725) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p16.setCreatedStamp(OffsetDateTime.now());
        list.add(p16);

        Product p17 = new Product();
        p17.setProductId("51981192");
        p17.setInternalName("51981192");
        p17.setProductName("DK625DEE - CIEL - 4XL");
        p17.setBrandName("ApexWear Industrial");
        p17.setPrimaryProductCategoryId("Apparel");
        p17.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p17.setDescription("DK625DEE - CIEL - 4XL (51981192) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p17.setCreatedStamp(OffsetDateTime.now());
        list.add(p17);

        Product p18 = new Product();
        p18.setProductId("68476673");
        p18.setInternalName("68476673");
        p18.setProductName("DP702DIC - TIMBER - 42-32");
        p18.setBrandName("ApexWear Industrial");
        p18.setPrimaryProductCategoryId("Apparel");
        p18.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p18.setDescription("DP702DIC - TIMBER - 42-32 (68476673) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p18.setCreatedStamp(OffsetDateTime.now());
        list.add(p18);

        Product p19 = new Product();
        p19.setProductId("58635073");
        p19.setInternalName("58635073");
        p19.setProductName("CMI9000CAR - BLACK - 10");
        p19.setBrandName("ApexWear Industrial");
        p19.setPrimaryProductCategoryId("Apparel");
        p19.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p19.setDescription("CMI9000CAR - BLACK - 10 (58635073) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p19.setCreatedStamp(OffsetDateTime.now());
        list.add(p19);

        Product p20 = new Product();
        p20.setProductId("74000739");
        p20.setInternalName("74000739");
        p20.setProductName("HJ57BER - BLACK - 5XL-T");
        p20.setBrandName("ApexWear Industrial");
        p20.setPrimaryProductCategoryId("Apparel");
        p20.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p20.setDescription("HJ57BER - BLACK - 5XL-T (74000739) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p20.setCreatedStamp(OffsetDateTime.now());
        list.add(p20);

        Product p21 = new Product();
        p21.setProductId("67932717");
        p21.setInternalName("67932717");
        p21.setProductName("WW602CWR - WINE - 2XL");
        p21.setBrandName("ApexWear Industrial");
        p21.setPrimaryProductCategoryId("Apparel");
        p21.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p21.setDescription("WW602CWR - WINE - 2XL (67932717) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p21.setCreatedStamp(OffsetDateTime.now());
        list.add(p21);

        Product p22 = new Product();
        p22.setProductId("51981184");
        p22.setInternalName("51981184");
        p22.setProductName("DK625DEE - CIEL - 3XL");
        p22.setBrandName("ApexWear Industrial");
        p22.setPrimaryProductCategoryId("Apparel");
        p22.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p22.setDescription("DK625DEE - CIEL - 3XL (51981184) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p22.setCreatedStamp(OffsetDateTime.now());
        list.add(p22);

        Product p23 = new Product();
        p23.setProductId("57841556");
        p23.setInternalName("57841556");
        p23.setProductName("K195CAR - HENNA HEATHER - M");
        p23.setBrandName("ApexWear Industrial");
        p23.setPrimaryProductCategoryId("Apparel");
        p23.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p23.setDescription("K195CAR - HENNA HEATHER - M (57841556) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p23.setCreatedStamp(OffsetDateTime.now());
        list.add(p23);

        Product p24 = new Product();
        p24.setProductId("58635081");
        p24.setInternalName("58635081");
        p24.setProductName("CMI9000CAR - BLACK - 12");
        p24.setBrandName("ApexWear Industrial");
        p24.setPrimaryProductCategoryId("Apparel");
        p24.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p24.setDescription("CMI9000CAR - BLACK - 12 (58635081) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p24.setCreatedStamp(OffsetDateTime.now());
        list.add(p24);

        Product p25 = new Product();
        p25.setProductId("71874997");
        p25.setInternalName("71874997");
        p25.setProductName("DK616TRBMDIC - TROPIC BLOOMS - S");
        p25.setBrandName("ApexWear Industrial");
        p25.setPrimaryProductCategoryId("Apparel");
        p25.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p25.setDescription("DK616TRBMDIC - TROPIC BLOOMS - S (71874997) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p25.setCreatedStamp(OffsetDateTime.now());
        list.add(p25);

        Product p26 = new Product();
        p26.setProductId("58635099");
        p26.setInternalName("58635099");
        p26.setProductName("CMI9000CAR - BLACK - 14");
        p26.setBrandName("ApexWear Industrial");
        p26.setPrimaryProductCategoryId("Apparel");
        p26.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p26.setDescription("CMI9000CAR - BLACK - 14 (58635099) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p26.setCreatedStamp(OffsetDateTime.now());
        list.add(p26);

        Product p27 = new Product();
        p27.setProductId("51956161");
        p27.setInternalName("51956161");
        p27.setProductName("EL915ELL - WHITE - 2XL");
        p27.setBrandName("ApexWear Industrial");
        p27.setPrimaryProductCategoryId("Apparel");
        p27.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p27.setDescription("EL915ELL - WHITE - 2XL (51956161) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p27.setCreatedStamp(OffsetDateTime.now());
        list.add(p27);

        Product p28 = new Product();
        p28.setProductId("46448371");
        p28.setInternalName("46448371");
        p28.setProductName("V5209VBH - TEAL BLUE - XS-P");
        p28.setBrandName("ApexWear Industrial");
        p28.setPrimaryProductCategoryId("Apparel");
        p28.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p28.setDescription("V5209VBH - TEAL BLUE - XS-P (46448371) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p28.setCreatedStamp(OffsetDateTime.now());
        list.add(p28);

        Product p29 = new Product();
        p29.setProductId("67932733");
        p29.setInternalName("67932733");
        p29.setProductName("WW602CWR - WINE - 4XL");
        p29.setBrandName("ApexWear Industrial");
        p29.setPrimaryProductCategoryId("Apparel");
        p29.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p29.setDescription("WW602CWR - WINE - 4XL (67932733) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p29.setCreatedStamp(OffsetDateTime.now());
        list.add(p29);

        Product p30 = new Product();
        p30.setProductId("73984497");
        p30.setInternalName("73984497");
        p30.setProductName("BSM41BER - SPACE BLUE - S");
        p30.setBrandName("ApexWear Industrial");
        p30.setPrimaryProductCategoryId("Apparel");
        p30.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p30.setDescription("BSM41BER - SPACE BLUE - S (73984497) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p30.setCreatedStamp(OffsetDateTime.now());
        list.add(p30);

        Product p31 = new Product();
        p31.setProductId("51956153");
        p31.setInternalName("51956153");
        p31.setProductName("EL915ELL - WHITE - XL");
        p31.setBrandName("ApexWear Industrial");
        p31.setPrimaryProductCategoryId("Apparel");
        p31.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p31.setDescription("EL915ELL - WHITE - XL (51956153) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p31.setCreatedStamp(OffsetDateTime.now());
        list.add(p31);

        Product p32 = new Product();
        p32.setProductId("73274236");
        p32.setInternalName("73274236");
        p32.setProductName("PL119SCC - TEAL - 2XL");
        p32.setBrandName("ApexWear Industrial");
        p32.setPrimaryProductCategoryId("Apparel");
        p32.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p32.setDescription("PL119SCC - TEAL - 2XL (73274236) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p32.setCreatedStamp(OffsetDateTime.now());
        list.add(p32);

        Product p33 = new Product();
        p33.setProductId("68476607");
        p33.setInternalName("68476607");
        p33.setProductName("DP702DIC - TIMBER - 38-34");
        p33.setBrandName("ApexWear Industrial");
        p33.setPrimaryProductCategoryId("Apparel");
        p33.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p33.setDescription("DP702DIC - TIMBER - 38-34 (68476607) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p33.setCreatedStamp(OffsetDateTime.now());
        list.add(p33);

        Product p34 = new Product();
        p34.setProductId("8523");
        p34.setInternalName("SC10RED");
        p34.setProductName("Red Kap Men's Long Sleeve Cotton Work Shirt");
        p34.setBrandName("ApexWear Industrial");
        p34.setPrimaryProductCategoryId("Tops & Shirts");
        p34.setMediumImageUrl("https://images.unsplash.com/photo-1521572267360-ee0c2909d518?w=800&q=80");
        p34.setDescription("Red Kap Men's Long Sleeve Cotton Work Shirt (SC10RED) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p34.setCreatedStamp(OffsetDateTime.now());
        list.add(p34);

        Product p35 = new Product();
        p35.setProductId("24379");
        p35.setInternalName("10021854ARI");
        p35.setProductName("Ariat Men's Rebar M4 DuraStretch Basic Boot Cut Jean");
        p35.setBrandName("Ariat Rebar");
        p35.setPrimaryProductCategoryId("Footwear");
        p35.setMediumImageUrl("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800&q=80");
        p35.setDescription("Ariat Men's Rebar M4 DuraStretch Basic Boot Cut Jean (10021854ARI) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p35.setCreatedStamp(OffsetDateTime.now());
        list.add(p35);

        Product p36 = new Product();
        p36.setProductId("24373");
        p36.setInternalName("10020820ARI");
        p36.setProductName("Ariat Men's Rebar M3 Loose DuraStretch Basic Straight Leg Jean");
        p36.setBrandName("Ariat Rebar");
        p36.setPrimaryProductCategoryId("Work Pants");
        p36.setMediumImageUrl("https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?w=800&q=80");
        p36.setDescription("Ariat Men's Rebar M3 Loose DuraStretch Basic Straight Leg Jean (10020820ARI) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p36.setCreatedStamp(OffsetDateTime.now());
        list.add(p36);

        Product p37 = new Product();
        p37.setProductId("67932741");
        p37.setInternalName("67932741");
        p37.setProductName("WW602CWR - WINE - 5XL");
        p37.setBrandName("ApexWear Industrial");
        p37.setPrimaryProductCategoryId("Apparel");
        p37.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p37.setDescription("WW602CWR - WINE - 5XL (67932741) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p37.setCreatedStamp(OffsetDateTime.now());
        list.add(p37);

        Product p38 = new Product();
        p38.setProductId("51956145");
        p38.setInternalName("51956145");
        p38.setProductName("EL915ELL - WHITE - XS");
        p38.setBrandName("ApexWear Industrial");
        p38.setPrimaryProductCategoryId("Apparel");
        p38.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p38.setDescription("EL915ELL - WHITE - XS (51956145) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p38.setCreatedStamp(OffsetDateTime.now());
        list.add(p38);

        Product p39 = new Product();
        p39.setProductId("54334554");
        p39.setInternalName("54334554");
        p39.setProductName("F52944XPRP - LAPD NAVY - 32-30");
        p39.setBrandName("ApexWear Industrial");
        p39.setPrimaryProductCategoryId("Apparel");
        p39.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p39.setDescription("F52944XPRP - LAPD NAVY - 32-30 (54334554) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p39.setCreatedStamp(OffsetDateTime.now());
        list.add(p39);

        Product p40 = new Product();
        p40.setProductId("24382");
        p40.setInternalName("10022608ARI");
        p40.setProductName("Ariat Men's Rebar M4 DuraStretch Edge Boot Cut Jean");
        p40.setBrandName("Ariat Rebar");
        p40.setPrimaryProductCategoryId("Footwear");
        p40.setMediumImageUrl("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800&q=80");
        p40.setDescription("Ariat Men's Rebar M4 DuraStretch Edge Boot Cut Jean (10022608ARI) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p40.setCreatedStamp(OffsetDateTime.now());
        list.add(p40);

        Product p41 = new Product();
        p41.setProductId("68476631");
        p41.setInternalName("68476631");
        p41.setProductName("DP702DIC - TIMBER - 40-32");
        p41.setBrandName("ApexWear Industrial");
        p41.setPrimaryProductCategoryId("Apparel");
        p41.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p41.setDescription("DP702DIC - TIMBER - 40-32 (68476631) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p41.setCreatedStamp(OffsetDateTime.now());
        list.add(p41);

        Product p42 = new Product();
        p42.setProductId("46448397");
        p42.setInternalName("46448397");
        p42.setProductName("V5209VBH - TEAL BLUE - S-P");
        p42.setBrandName("ApexWear Industrial");
        p42.setPrimaryProductCategoryId("Apparel");
        p42.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p42.setDescription("V5209VBH - TEAL BLUE - S-P (46448397) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p42.setCreatedStamp(OffsetDateTime.now());
        list.add(p42);

        Product p43 = new Product();
        p43.setProductId("23027");
        p43.setInternalName("103065CAR");
        p43.setProductName("Carhartt Men's Silvermine Cap");
        p43.setBrandName("Carhartt Industrial");
        p43.setPrimaryProductCategoryId("Accessories");
        p43.setMediumImageUrl("https://images.unsplash.com/photo-1576871337632-b9aef4c17ab9?w=800&q=80");
        p43.setDescription("Carhartt Men's Silvermine Cap (103065CAR) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p43.setCreatedStamp(OffsetDateTime.now());
        list.add(p43);

        Product p44 = new Product();
        p44.setProductId("25683");
        p44.setInternalName("DK853FGPLDED");
        p44.setProductName("Dickies EDS Women's Fading Plaid Print Scrub Top");
        p44.setBrandName("Dickies Genuine");
        p44.setPrimaryProductCategoryId("Tops & Shirts");
        p44.setMediumImageUrl("https://images.unsplash.com/photo-1521572267360-ee0c2909d518?w=800&q=80");
        p44.setDescription("Dickies EDS Women's Fading Plaid Print Scrub Top (DK853FGPLDED) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p44.setCreatedStamp(OffsetDateTime.now());
        list.add(p44);

        Product p45 = new Product();
        p45.setProductId("24383");
        p45.setInternalName("10023063ARI");
        p45.setProductName("Men's Rebar Wedge Pull-On Waterproof Composite Toe Wellington Work Boot");
        p45.setBrandName("ApexWear Industrial");
        p45.setPrimaryProductCategoryId("Footwear");
        p45.setMediumImageUrl("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800&q=80");
        p45.setDescription("Men's Rebar Wedge Pull-On Waterproof Composite Toe Wellington Work Boot (10023063ARI) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p45.setCreatedStamp(OffsetDateTime.now());
        list.add(p45);

        Product p46 = new Product();
        p46.setProductId("67932759");
        p46.setInternalName("67932759");
        p46.setProductName("WW602CWR - WINE - XXS");
        p46.setBrandName("ApexWear Industrial");
        p46.setPrimaryProductCategoryId("Apparel");
        p46.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p46.setDescription("WW602CWR - WINE - XXS (67932759) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p46.setCreatedStamp(OffsetDateTime.now());
        list.add(p46);

        Product p47 = new Product();
        p47.setProductId("51956137");
        p47.setInternalName("51956137");
        p47.setProductName("EL915ELL - WHITE - L");
        p47.setBrandName("ApexWear Industrial");
        p47.setPrimaryProductCategoryId("Apparel");
        p47.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p47.setDescription("EL915ELL - WHITE - L (51956137) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p47.setCreatedStamp(OffsetDateTime.now());
        list.add(p47);

        Product p48 = new Product();
        p48.setProductId("51956129");
        p48.setInternalName("51956129");
        p48.setProductName("EL915ELL - WHITE - M");
        p48.setBrandName("ApexWear Industrial");
        p48.setPrimaryProductCategoryId("Apparel");
        p48.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p48.setDescription("EL915ELL - WHITE - M (51956129) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p48.setCreatedStamp(OffsetDateTime.now());
        list.add(p48);

        Product p49 = new Product();
        p49.setProductId("59889182");
        p49.setInternalName("59889182");
        p49.setProductName("PL605RXS - TEAL - 2XL");
        p49.setBrandName("ApexWear Industrial");
        p49.setPrimaryProductCategoryId("Apparel");
        p49.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p49.setDescription("PL605RXS - TEAL - 2XL (59889182) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p49.setCreatedStamp(OffsetDateTime.now());
        list.add(p49);

        Product p50 = new Product();
        p50.setProductId("74264731");
        p50.setInternalName("74264731");
        p50.setProductName("SS600DIC - DARK NAVY - L-T");
        p50.setBrandName("ApexWear Industrial");
        p50.setPrimaryProductCategoryId("Apparel");
        p50.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p50.setDescription("SS600DIC - DARK NAVY - L-T (74264731) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p50.setCreatedStamp(OffsetDateTime.now());
        list.add(p50);

        Product p51 = new Product();
        p51.setProductId("73274210");
        p51.setInternalName("73274210");
        p51.setProductName("PL119SCC - TEAL - XS");
        p51.setBrandName("ApexWear Industrial");
        p51.setPrimaryProductCategoryId("Apparel");
        p51.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p51.setDescription("PL119SCC - TEAL - XS (73274210) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p51.setCreatedStamp(OffsetDateTime.now());
        list.add(p51);

        Product p52 = new Product();
        p52.setProductId("51824368");
        p52.setInternalName("51824368");
        p52.setProductName("SK202SKE - HUNTER GREEN - XXS-P");
        p52.setBrandName("ApexWear Industrial");
        p52.setPrimaryProductCategoryId("Apparel");
        p52.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p52.setDescription("SK202SKE - HUNTER GREEN - XXS-P (51824368) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p52.setCreatedStamp(OffsetDateTime.now());
        list.add(p52);

        Product p53 = new Product();
        p53.setProductId("73274202");
        p53.setInternalName("73274202");
        p53.setProductName("PL119SCC - TEAL - L");
        p53.setBrandName("ApexWear Industrial");
        p53.setPrimaryProductCategoryId("Apparel");
        p53.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p53.setDescription("PL119SCC - TEAL - L (73274202) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p53.setCreatedStamp(OffsetDateTime.now());
        list.add(p53);

        Product p54 = new Product();
        p54.setProductId("43581679");
        p54.setInternalName("43581679");
        p54.setProductName("WW630CWS - PEWTER - XS");
        p54.setBrandName("ApexWear Industrial");
        p54.setPrimaryProductCategoryId("Apparel");
        p54.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p54.setDescription("WW630CWS - PEWTER - XS (43581679) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p54.setCreatedStamp(OffsetDateTime.now());
        list.add(p54);

        Product p55 = new Product();
        p55.setProductId("34115164");
        p55.setInternalName("34115164");
        p55.setProductName("C52110PCCF - ELECTRIC VIOLET - S-P");
        p55.setBrandName("ApexWear Industrial");
        p55.setPrimaryProductCategoryId("Apparel");
        p55.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p55.setDescription("C52110PCCF - ELECTRIC VIOLET - S-P (34115164) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p55.setCreatedStamp(OffsetDateTime.now());
        list.add(p55);

        Product p56 = new Product();
        p56.setProductId("43542085");
        p56.setInternalName("43542085");
        p56.setProductName("DC412DCF - RED - 5XL");
        p56.setBrandName("ApexWear Industrial");
        p56.setPrimaryProductCategoryId("Apparel");
        p56.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p56.setDescription("DC412DCF - RED - 5XL (43542085) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p56.setCreatedStamp(OffsetDateTime.now());
        list.add(p56);

        Product p57 = new Product();
        p57.setProductId("74264749");
        p57.setInternalName("74264749");
        p57.setProductName("SS600DIC - DARK NAVY - XL-T");
        p57.setBrandName("ApexWear Industrial");
        p57.setPrimaryProductCategoryId("Apparel");
        p57.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p57.setDescription("SS600DIC - DARK NAVY - XL-T (74264749) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p57.setCreatedStamp(OffsetDateTime.now());
        list.add(p57);

        Product p58 = new Product();
        p58.setProductId("70766616");
        p58.setInternalName("70766616");
        p58.setProductName("SAGAWHICINF - WHITE ICE - 7.5-M");
        p58.setBrandName("ApexWear Industrial");
        p58.setPrimaryProductCategoryId("Apparel");
        p58.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p58.setDescription("SAGAWHICINF - WHITE ICE - 7.5-M (70766616) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p58.setCreatedStamp(OffsetDateTime.now());
        list.add(p58);

        Product p59 = new Product();
        p59.setProductId("51956111");
        p59.setInternalName("51956111");
        p59.setProductName("EL915ELL - WHITE - S");
        p59.setBrandName("ApexWear Industrial");
        p59.setPrimaryProductCategoryId("Apparel");
        p59.setMediumImageUrl("https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?w=800&q=80");
        p59.setDescription("EL915ELL - WHITE - S (51956111) - Official industrial certified workwear with reinforced stitching, multi-hazard resistance, and ergonomic fit.");
        p59.setCreatedStamp(OffsetDateTime.now());
        list.add(p59);

        productRepository.saveAll(list);
        log.info("Successfully loaded full catalog of {} products from postgres entity dataset.", productRepository.count());
    }
}
