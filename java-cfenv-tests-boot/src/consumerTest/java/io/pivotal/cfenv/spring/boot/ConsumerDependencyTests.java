/*
 * Copyright 2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.pivotal.cfenv.spring.boot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConsumerDependencyTests {

	@Test
	void genaiPreservesApplicationBootVersion(@TempDir Path application) throws IOException {
		Files.writeString(application.resolve("settings.gradle"), "rootProject.name = 'cfenv-consumer'\n");
		Files.writeString(application.resolve("build.gradle"), """
				plugins { id 'java' }

				repositories {
				    maven {
				        url = uri(providers.gradleProperty('cfenvRepository').get())
				        content { includeGroup('io.pivotal.cfenv') }
				    }
				    mavenCentral()
				}

				dependencies {
				    implementation platform('org.springframework.boot:spring-boot-dependencies:3.5.0')
				    implementation 'org.springframework.boot:spring-boot-starter'
				    implementation "io.pivotal.cfenv:java-cfenv-boot-tanzu-genai:${providers.gradleProperty('cfenvVersion').get()}"
				}

				tasks.register('verifyBootVersion') {
				    doLast {
				        def runtime = configurations.runtimeClasspath
				        runtime.resolve()
				        def boot = runtime.incoming.resolutionResult.allComponents*.moduleVersion.findAll {
				            it?.group == 'org.springframework.boot'
				        }
				        assert boot*.name.containsAll(['spring-boot', 'spring-boot-autoconfigure']) : boot
				        assert boot.every { it.version == '3.5.0' } : boot
				    }
				}
				""");

		GradleRunner.create()
				.withProjectDir(application.toFile())
				.withArguments("verifyBootVersion", "--max-workers=2",
						"-PcfenvRepository=" + System.getProperty("cfenv.consumerRepository"),
						"-PcfenvVersion=" + System.getProperty("cfenv.version"))
				.build();
	}
}
