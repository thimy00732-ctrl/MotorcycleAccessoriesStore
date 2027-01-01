/*
 * Copyright 2013-2018 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package phukienxemay;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class LegacyRoutesIntegrationTests {

	@Autowired MockMvc mvc;

	@Test
	@WithMockUser(roles = "MANAGER")
	void removedLegacyEndpointsAreNotAvailable() throws Exception {

		mvc.perform(get("/register")).andExpect(status().isNotFound());
		mvc.perform(get("/dvds")).andExpect(status().isNotFound());
		mvc.perform(get("/blurays")).andExpect(status().isNotFound());
		mvc.perform(get("/disc/1")).andExpect(status().isNotFound());
		mvc.perform(get("/customers")).andExpect(status().isNotFound());
		mvc.perform(get("/cart")).andExpect(status().isNotFound());
		mvc.perform(get("/orders")).andExpect(status().isNotFound());
	}
}
