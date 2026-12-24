# Third-party notices

Middle-earth is All Rights Reserved, Copyright (c) 2023 Jukoz and the Seven Stars team (see LICENSE). This file lists
the outside work that parts of the mod build on.

## Simplex noise

`features/generation/noise/SimplexNoise.java` is Stefan Gustavson's public-domain simplex noise (2012-03-09), with his
header kept. Credit to Stefan Gustavson, as he asks.

## Perlin permutation table

`features/generation/noise/PerlinPermutation.java` uses Ken Perlin's reference permutation table from his improved
noise reference implementation.

## Star positions

The night sky's stars (`textures/environment/night_stars.png`, `shaders/core/me_night_sky.fsh`) are placed from the
Yale Bright Star Catalogue, 5th revised edition (Hoffleit & Warren, 1991), via the NASA Astronomical Data Center.

## Terrain detail

The relief terrain data takes fine surface texture from the public Copernicus DEM GLO-30 (17 tiles from the AWS Open
Data bucket copernicus-dem-30m), adapted as detail on Middle-earth's mountain ranges:

Produced using Copernicus WorldDEM-30 © DLR e.V. 2010-2014 and © Airbus Defence and Space GmbH 2014-2018 provided
under COPERNICUS by the European Union and ESA; all rights reserved.

## XZ for Java

The relief data and the bundled map are unpacked with XZ for Java (org.tukaani:xz), by Lasse Collin and
contributors, released into the public domain (0BSD for newer releases).

## Fabric Permissions API

Permission checks use fabric-permissions-api (me.lucko:fabric-permissions-api), Copyright (c) lucko (Luck) and
contributors, under the MIT License. It is bundled in the mod jar with its licence.

## Instrument notes

The harp, flute, signal horn and drum notes (`sounds/instruments/`) are cut, pitched and re-encoded from the
Versilian Studios Chamber Orchestra 2 Community Edition samples (github.com/sgossner/VSCO-2-CE), released into the
public domain under CC0 1.0. Credit to Versilian Studios and Sam Gossner.

## Minecraft

Some textures are recoloured from Minecraft's own textures, and the shader overrides under `assets/minecraft/shaders`
are modified from Minecraft's shaders. Minecraft and its assets are the property of Mojang Studios and are used under
the Minecraft Usage Guidelines. Players need their own copy of Minecraft.
