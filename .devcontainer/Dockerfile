FROM eclipse-temurin:17-jdk

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
    tar \
    wget \
    git \
    build-essential \
    gdb \
    lcov \
    pkg-config \
    libbz2-dev \
    libffi-dev \
    libgdbm-dev \
    libgdbm-compat-dev \
    liblzma-dev \
    libncurses5-dev \
    libreadline6-dev \
    libsqlite3-dev \ 
    libssl-dev \
    lzma \
    lzma-dev \
    tk-dev \
    uuid-dev \
    zlib1g-dev \
    libzstd-dev

RUN echo ttf-mscorefonts-installer msttcorefonts/accepted-mscorefonts-eula select true | debconf-set-selections 
RUN apt-get install -y ttf-mscorefonts-installer

# common for all images
ENV MAVEN_HOME=/usr/share/maven

COPY --from=maven:3.9.2-eclipse-temurin-11 ${MAVEN_HOME} ${MAVEN_HOME}
COPY --from=maven:3.9.2-eclipse-temurin-11 /usr/local/bin/mvn-entrypoint.sh /usr/local/bin/mvn-entrypoint.sh
COPY --from=maven:3.9.2-eclipse-temurin-11 /usr/share/maven/ref/settings-docker.xml /usr/share/maven/ref/settings-docker.xml

RUN ln -s ${MAVEN_HOME}/bin/mvn /usr/bin/mvn

ARG MAVEN_VERSION=3.9.2
ARG USER_HOME_DIR="/workspace"
ENV MAVEN_CONFIG="$USER_HOME_DIR/.m2"

# Get Python 3.10
RUN mkdir /tmp/python && \
    cd /tmp/python && \
    wget -c https://www.python.org/ftp/python/3.10.0/Python-3.10.0.tgz --no-check-certificate  && \
    tar -xvf Python-3.10.0.tgz

# Install Python 3.10
RUN cd /tmp/python/Python-3.10.0 && \
    ./configure --enable-optimizations && \
    make && \
    make install && \
    ln -s /usr/local/bin/python3.10 /usr/bin/python

# Install useful Python libraries 
RUN python -m pip install pandas matplotlib tabulate

# Clean docker
RUN rm -Rf \
    /tmp/python \
    /var/lib/apt/lists/*

ENTRYPOINT ["/usr/local/bin/mvn-entrypoint.sh"]
CMD ["mvn"]
