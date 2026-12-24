# Jiiify Presentation (JPv3) <br>[![IIIF Presentation 3.0](https://img.shields.io/badge/IIIF%20Presentation-3.0-brightgreen)](https://iiif.io/api/presentation/3.0/) [![Project Status: WIP – Initial development is in progress, but there has not yet been a stable, usable release suitable for the public.](https://www.repostatus.org/badges/latest/wip.svg)](https://www.repostatus.org/#wip) [![Build Status](https://img.shields.io/github/actions/workflow/status/ksclarke/jiiify-presentation/build.yml?branch=jackson-rewrite&event=push&label=ci)](https://github.com/ksclarke/jiiify-presentation/actions/workflows/build.yml) [![Maven](https://img.shields.io/maven-metadata/v/https/repo1.maven.org/maven2/info/freelibrary/jiiify-presentation-v3/maven-metadata.xml.svg?colorB=brightgreen)](https://search.maven.org/artifact/info.freelibrary/jiiify-presentation-v3) [![Javadocs](https://javadoc.io/badge2/info.freelibrary/jiiify-presentation-v3/latest/javadoc.svg)](https://javadoc.io/doc/info.freelibrary/jiiify-presentation-v3/latest/index.html)

Jiiify Presentation is a [IIIF Presentation](http://iiif.io/api/presentation) library for Java. It does not contain a
manifest server. While it could be used to write such a server, its purpose is just to provide a way to work with IIIF
manifests.

*Warning:* The API for v3 is still being actively developed. There will be breaking changes in the `v3` branch before
the library reaches version 1.0.0. After the stable release, the project will use
[semantic versioning](https://semver.org/) to represent the types of ongoing changes being made.

### Prerequisites

* JDK >= 21, to use or build the library
* Maven >= 3.9.0, to build the project
* GraalVM for JDK >= 25, only to build the project with its `native` profile

### Installation

Add the library to your project's Maven dependencies, using the version shown in the Maven badge above:

    <dependency>
      <groupId>info.freelibrary</groupId>
      <artifactId>jiiify-presentation-v3</artifactId>
      <version>${jiiify.presentation.version}</version>
    </dependency>

The library is a named Java module. To use it from a modular application, add this to your `module-info.java`:

    requires info.freelibrary.iiif.presentation.v3;

It works on the class path, too.

### Getting Started

A basic example of reading a manifest, changing it, and writing it out again:

    var manifestor = new Manifestor();
    var manifest = manifestor.readManifest(new File("src/test/resources/json/z1960050.json"));

    manifest.getMetadata().add(new Metadata("Contributor", "Your Name"));
    manifestor.write(manifest, File.createTempFile("z1960050", ".json"));

An example of creating a manifest with a single image on its one canvas:

    var manifest = new Manifest("https://example.org/iiif/book1/manifest", new Label("en", "Book 1"));
    var canvas = new Canvas(MinterFactory.getMinter(manifest), new Label("en", "Page 1"));
    var image = new ImageContent("https://example.org/images/page1.jpg").setWidthHeight(1200, 1800);

    manifest.setCanvases(canvas.setWidthHeight(1200, 1800).paintWith(image));
    new Manifestor().write(manifest, new File("manifest.json"));

The minter from `MinterFactory` creates the IDs of the canvas, and of the annotation page and annotation that
`paintWith` adds, from the manifest's ID (for instance, `https://example.org/iiif/book1/manifest/canvas-q0rg`). To
create IDs some other way, implement `Minter` and pass your own minter to the constructors that take one.

To learn more about how to use the library, consult its Javadocs. To build them for the code you've checked out, run
`mvn javadoc:javadoc` and open `target/reports/apidocs/index.html`. The Javadocs for the latest release are at
[javadoc.io](https://javadoc.io/doc/info.freelibrary/jiiify-presentation-v3/latest/index.html).

### Building the Project

To check the project out and build it, type:

    git clone https://github.com/ksclarke/jiiify-presentation.git
    cd jiiify-presentation
    git fetch origin
    git checkout -b v3 origin/v3
    mvn verify

_Note:_ If you build the project with one of the custom profiles defined in the POM, please remember to run `mvn clean`
before building again with a different profile (including the default profile).

To build a native shared library with GraalVM, run: `mvn -Pnative package`

### Spec/Cookbook Compliance

Jiiify Presentation (JPv3) uses the IIIF Presentation [cookbooks](https://iiif.io/api/cookbook/index.html) as an
indicator of v3 support. Consult the JPv3 [documentation](docs/content/en/docs/recipes/_index.md) to see which cookbooks
are fully supported, partially supported, or not yet supported. Not all cookbooks have been completely fleshed out yet
so this list will be frequently updated until they are all completed.

### Contact

If you encounter a problem, please feel free to open a ticket in the project's
[issues queue](https://github.com/ksclarke/jiiify-presentation/issues "GitHub Issues Queue"). If you have a question,
feel free to use the project's [discussion board](https://github.com/ksclarke/jiiify-presentation/discussions). Please
specify which branch or version of jiiify-presentation you're using.

