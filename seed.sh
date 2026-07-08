#!/usr/bin/env bash
# Carga datos de prueba usando endpoints REST de Sabore API.
#
# PostgreSQL solo vía docker exec (contenedor sabore-db) para lecturas:
#   - SELECT código de verificación (POST /verificar-usuario)
#   - SELECT conteos idempotencia / reporte
#
# Bloqueo de cuentas vía API (JWT admin):
#   GET /administradores/clientes|locales?email=… → id
#   PUT /administradores/usuarios/{id}/bloquear
#
# Prerrequisitos: bash, curl, docker, contenedor sabore-db corriendo,
# API levantada, APP_TOMTOM_API_KEY con créditos en .env (si no hay cuota,
# el script aborta con un mensaje detallado antes de registrar usuarios).
#
# Uso:
#   ./seed.sh --env .env
#   ./seed.sh --env .env --quick

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SEED_IMAGES_DIR="${SCRIPT_DIR}/docs/seed"
SEED_AVATARES_DIR="${SEED_IMAGES_DIR}/avatares"
SEED_PLATOS_DIR="${SEED_IMAGES_DIR}/platos"

PASSWORD="Secret1!"
DB_CONTAINER="sabore-db"

# Menú seed por local aprobado: nombre|descripcion|precio|categoriaId|disponible
# Categorías al arranque (ids 1–6): Carnes, Pastas, Pizzas, Hamburguesas, Ensaladas, Postres
# Cada local aprobado tiene 30 nombres distintos (180 platos únicos en total).

SEED_PLATOS_MENU_A=(
  "Chivito al plato|Jamón, queso, huevo frito, lechuga, tomate y papas fritas|480|1|true"
  "Entraña a la parrilla|Corte premium con chimichurri casero y guarnición|520|1|true"
  "Milanesa napolitana|Con salsa de tomate, jamón y mozzarella gratinada|390|1|true"
  "Costillar de cerdo ahumado|Costillas lentas 8 h con salsa BBQ ahumada|460|1|false"
  "Suprema rellena|Rellena de jamón y queso con puré de papas|410|1|false"
  "Ravioles de ricota|Con salsa fileto y albahaca fresca|340|2|true"
  "Ñoquis del 29|Con salsa bolognesa de la casa|320|2|true"
  "Canelones de espinaca|Gratinados con bechamel y queso parmesano|350|2|true"
  "Tagliatelle al pesto|Albahaca, piñones, ajo y aceite de oliva|330|2|false"
  "Lasagna bolognesa|Capas de pasta, ragú y bechamel al horno|370|2|false"
  "Margherita clásica|Salsa de tomate, mozzarella y albahaca|290|3|true"
  "Fugazzeta rellena|Cebolla caramelizada y queso provolone|310|3|true"
  "Cuatro quesos|Provolone, roquefort, parmesano y mozzarella|330|3|true"
  "Napolitana especial|Jamón, morrones y aceitunas verdes|300|3|false"
  "Muzzarella con aceitunas|Clásica muzza con orégano y aceitunas negras|270|3|false"
  "Clásica Sabore|Carne 150 g, lechuga, tomate, cebolla morada y papas|280|4|true"
  "Doble cheddar|Doble carne con cheddar fundido y bacon crocante|340|4|true"
  "Bacon y cebolla caramelizada|Cebolla en miel, bacon ahumado y queso|320|4|true"
  "Veggie con hummus|Medallón de garbanzos, hummus, rúcula y tomate|260|4|false"
  "BBQ ahumada|Carne con salsa BBQ, aros de cebolla y cheddar|310|4|false"
  "César con pollo|Lechuga romana, crutones, parmesano y aderezo casero|250|5|true"
  "Caprese fresca|Tomate, mozzarella de búfala, albahaca y aceite de oliva|230|5|true"
  "Quinoa y aguacate|Quinoa tibia, palta, cherry y vinagreta de limón|240|5|true"
  "Mixta de estación|Verdes de hoja, zanahoria, remolacha y semillas|220|5|false"
  "Atún mediterránea|Atún, huevo, aceitunas, tomate y cebolla morada|260|5|false"
  "Chocotorta casera|Galletas de chocolate, dulce de leche y crema|180|6|true"
  "Flan con dulce de leche|Flan casero con dulce de leche y crema|160|6|true"
  "Brownie con helado|Brownie tibio con helado de vainilla|190|6|true"
  "Panqueques de manzana|Con manzanas caramelizadas y crema|170|6|false"
  "Tiramisú clásico|Bizcocho, mascarpone, café y cacao amargo|200|6|false"
)

SEED_PLATOS_MENU_B=(
  "Picanha con chimichurri|Corte brasileño a la parrilla con yuca frita|510|1|true"
  "Bife de chorizo|400 g con papas rústicas y ensalada criolla|490|1|true"
  "Pollo al disco|Pollo desmenuzado con verduras al disco|380|1|true"
  "Asado de tira|Corte parrillero lento con sal gruesa|470|1|false"
  "Matambre a la pizza|Matambre relleno gratinado con mozarella|430|1|false"
  "Sorrentinos de jamón|Rellenos de jamón y queso con crema de puerro|360|2|true"
  "Capeletis en salsa rosé|De cordero con salsa tomate y crema|340|2|true"
  "Spaghetti carbonara|Guanciale, huevo, pecorino y pimienta negra|350|2|true"
  "Fetuccini Alfredo|Crema, parmesano y mantequilla|330|2|false"
  "Raviolones de cordero|Grandes ravioles con menta y ricota|390|2|false"
  "Romana con anchoas|Tomate, mozzarella, anchoas y aceitunas|300|3|true"
  "Calabresa con morrones|Salame calabresa, morrones asados y orégano|310|3|true"
  "Prosciutto e rúcula|Jamón crudo, rúcula y parmesano en láminas|340|3|true"
  "Champiñones gratinada|Champiñones salteados, ajo y queso fundido|290|3|false"
  "Palmitos con salsa golf|Palmitos, jamón cocido y salsa golf|280|3|false"
  "Uruguaya con frita|Carne, jamón, queso, huevo y papas fritas|320|4|true"
  "Triple bacon|Triple carne, triple bacon y cheddar|360|4|true"
  "Pollo crispy|Suprema empanizada, coleslaw y mayo de ajo|300|4|true"
  "Portobello grillada|Hongo portobello, pesto y queso de cabra|270|4|false"
  "Cordero patagónico|Carne de cordero, menta y cebolla morada|350|4|false"
  "Griega con feta|Tomate, pepino, aceitunas, cebolla y queso feta|240|5|true"
  "Tibet con salmón|Salmón ahumado, arroz integral y sésamo|270|5|true"
  "Waldorf clásica|Manzana, apio, nueces y mayonesa suave|230|5|true"
  "Verde detox|Espinaca, kale, pepino y vinagreta cítrica|210|5|false"
  "Poke bowl de atún|Atún marinado, arroz, edamame y palta|290|5|false"
  "Alfajor de maicena|Dulce de leche artesanal y coco rallado|170|6|true"
  "Torta Rogel|Capas de hojaldre, dulce de leche y merengue|190|6|true"
  "Helado de dulce de leche|Dos bochas con salsa de frutos rojos|160|6|true"
  "Budín de pan|Con salsa inglesa y crema chantilly|150|6|false"
  "Copa suiza|Helado, crema, frutas y salsa de chocolate|180|6|false"
)

SEED_PLATOS_MENU_C=(
  "Osobuco braseado|Con puré de zapallo y reducción de vino tinto|450|1|true"
  "Bondiola glaseada|Bondiola de cerdo con miel y mostaza|420|1|true"
  "Vacío a las brasas|Vacío uruguayo con chimichurri picante|500|1|true"
  "Pollo al horno con limón|Pollo entero con hierbas y papas|400|1|false"
  "Carre de cerdo|Carre glaseado con salsa de naranja|440|1|false"
  "Gnocchi gorgonzola|Ñoquis de papa con crema de gorgonzola|340|2|true"
  "Pappardelle al ragú|Cinta ancha con ragú de ternera|370|2|true"
  "Lasaña de berenjena|Berenjena, ricota, tomate y albahaca|330|2|true"
  "Tallarines saltados|Con verduras, salsa de soja y jengibre|310|2|false"
  "Agnolottis de calabaza|Rellenos de calabaza asada y amaretto|360|2|false"
  "Muzza con orégano|Clásica muzzarella con salsa de tomate|260|3|true"
  "Pizza blanca|Base con ricotta, ajo confitado y rúcula|290|3|true"
  "Barbacoa con carne|Carne desmechada, cebolla y salsa BBQ|320|3|true"
  "Veggie mediterránea|Berenjena, zucchini, tomate y aceitunas|280|3|false"
  "Fainá al molde|Base de garbanzo crujiente para compartir|240|3|false"
  "Manhattan cebolla crujiente|Carne, cebolla empanizada y salsa especial|310|4|true"
  "BBQ Texana|Carne ahumada, aros de cebolla y jalapeños|330|4|true"
  "Mediterránea tzatziki|Pollo, tzatziki, tomate seco y rúcula|300|4|true"
  "Queso azul y pera|Carne, queso azul, pera caramelizada|340|4|false"
  "Smash simple|Carne prensada, cheddar y pepinillos|290|4|false"
  "César de camarones|Lechuga romana, camarones grillados y crutones|280|5|true"
  "Endivia con pera|Endivia, pera, nueces y queso azul|250|5|true"
  "Rúcula parmesano|Rúcula, parmesano, tomates cherry y limón|220|5|true"
  "Mix de granos|Quinoa, lentejas, garbanzos y vinagreta|230|5|false"
  "Coleslaw cremosa|Repollo, zanahoria y aderezo casero|200|5|false"
  "Lemon pie|Tarta de limón con merengue italiano|180|6|true"
  "Cheesecake frutos rojos|Base de galleta y coulis de berries|200|6|true"
  "Profiteroles|Con crema pastelera y chocolate|190|6|true"
  "Mousse de chocolate|Amargo 70 % con crocante de almendras|170|6|false"
  "Arroz con leche|Con canela, ralladura de limón y dulce de leche|160|6|false"
)

SEED_PLATOS_MENU_D=(
  "Pamplona de pollo|Rollo de pollo relleno con jamón y queso|410|1|true"
  "T bone parrillera|Corte T-bone con sal parrillera y papas|540|1|true"
  "Lomo envuelto en panceta|Lomo de cerdo con hierbas y reducción|480|1|true"
  "Chori parrillero|Chorizo artesanal con pan criollo|350|1|false"
  "Pechuga a la plancha|Con verduras grilladas y limón|370|1|false"
  "Malfatti de espinaca|Bolitas de ricota y espinaca con manteca|330|2|true"
  "Capeletis de carne|Rellenos de carne con caldo de verduras|340|2|true"
  "Tallarines verdes|Con pesto, crema y parmesano|320|2|true"
  "Rigatoni amatriciana|Tomate, guanciale y pecorino romano|350|2|false"
  "Canelones de pollo|Gratinados con bechamel y jamón|360|2|false"
  "Pizza Detroiter|Base crujiente, pepperoni y queso hasta el borde|310|3|true"
  "Pepperoni doble|Doble pepperoni y extra mozzarella|300|3|true"
  "Bianca con ricotta|Ricotta, ajo, espinaca y aceite de trufa|320|3|true"
  "Capresse al horno|Tomate, mozzarella fresca y albahaca|290|3|false"
  "Jamón crudo y rúcula|Jamón serrano, rúcula y parmesano|340|3|false"
  "Onion smash|Carne prensada, cebolla a la plancha y cheddar|300|4|true"
  "Triple queso provolone|Triple carne con provolone fundido|350|4|true"
  "Pollo buffalo|Pollo picante, blue cheese y apio|310|4|true"
  "Vegetariana de lentejas|Medallón de lentejas, rúcula y tomate|270|4|false"
  "Americana XL|Carne XL, lechuga, tomate, cebolla y salsas|330|4|false"
  "Niçoise clásica|Atún, huevo, papa, aceitunas y alcaparras|270|5|true"
  "Burrata y tomate|Burrata fresca, tomate heirloom y pesto|260|5|true"
  "Espinaca con berries|Espinaca baby, frutos rojos y nueces|240|5|true"
  "Choclo y palta|Choclo, palta, tomate cherry y cilantro|230|5|false"
  "Salmón ahumado|Mix verde, salmón, alcaparras y huevo|290|5|false"
  "Selva negra|Torta de chocolate, crema y cerezas|200|6|true"
  "Budín inglés|Con crema inglesa y pasas de uva|170|6|true"
  "Helado trilogía|Chocolate, vainilla y dulce de leche|160|6|true"
  "Postre Vigilante|Queso y dulce de batata o membrillo|140|6|false"
  "Rogel de coco|Capas finas con dulce de leche y coco|190|6|false"
)

SEED_PLATOS_MENU_E=(
  "Cordero al horno|Cordero deshuesado con romero y papas|470|1|true"
  "Lomo Wellington|Lomo envuelto en hojaldre con duxelles|530|1|true"
  "Milanesa a caballo|Con salsa criolla y huevo frito|400|1|true"
  "Rabo de toro|Estofado lento con vino tinto|450|1|false"
  "Cerdo a la mostaza|Lomo de cerdo con salsa Dijon|420|1|false"
  "Tortellini de queso|Rellenos con ricota y parmesano|350|2|true"
  "Penne arrabbiata|Tomate picante, ajo y albahaca|310|2|true"
  "Linguine vongole|Almejas frescas, vino blanco y perejil|380|2|true"
  "Rotini primavera|Verduras de estación y crema ligera|300|2|false"
  "Tortelloni de setas|Champiñones, trufa y mantequilla|360|2|false"
  "Stromboli italiano|Rollo de pizza relleno de salame|320|3|true"
  "Marinara sin queso|Tomate, ajo, orégano y aceite de oliva|250|3|true"
  "Primavera con jamón|Jamón cocido, morrones y aceitunas|290|3|true"
  "Trentina con salame|Salame picante, cebolla y provolone|300|3|false"
  "Funghi porcini|Champiñones porcini, ajo y perejil|310|3|false"
  "Clásica con papas|Carne, cheddar, lechuga y papas caseras|290|4|true"
  "Hawaiana tropical|Piña caramelizada, jamón y queso|300|4|true"
  "Blue cheese deluxe|Carne, queso azul y cebolla morada|330|4|true"
  "Champiñón suizo|Medallón de portobello y queso gruyère|270|4|false"
  "Tex Mex jalapeño|Carne, jalapeños, guacamole y nachos|320|4|false"
  "Italiana con salami|Lechuga, salami, aceitunas y parmesano|260|5|true"
  "Frutas de estación|Mix de hojas verdes y frutas frescas|240|5|true"
  "Kale con granada|Kale, granada, queso feta y nueces|250|5|true"
  "Lentejas tibias|Lentejas, espinaca y aderezo de mostaza|220|5|false"
  "Ensalada tibia|Verduras asadas, rúcula y vinagreta balsámica|230|5|false"
  "Crème brûlée|Crema quemada con vainilla y azúcar caramelizado|190|6|true"
  "Pavlova frutas|Merengue con crema y frutos del bosque|180|6|true"
  "Gelato artesanal|Tres sabores con fruta y menta fresca|170|6|true"
  "Milhojas casero|Hojaldre, crema pastelera y azúcar impalpable|200|6|false"
  "Isla flotante|Merengue sobre crema inglesa y caramelo|160|6|false"
)

SEED_PLATOS_MENU_F=(
  "Brochetas mixtas|Carne, pollo y verduras a la parrilla|440|1|true"
  "Pollo al curry|Muslos de pollo con arroz basmati|390|1|true"
  "Entrecot provenzal|Entrecot con hierbas y mantequilla|510|1|true"
  "Riñones al jerez|Riñones salteados con cebolla y jerez|380|1|false"
  "Patagonia de cordero|Corte patagónico con salsa de menta|490|1|false"
  "Ravioles de calabaza|Calabaza asada, ricota y nuez moscada|340|2|true"
  "Fusilli al dente|Con pesto rojo y tomates secos|320|2|true"
  "Bucatini amatriciana|Guanciale, tomate y pecorino|360|2|true"
  "Penne al vodka|Salsa rosada con vodka y crema|330|2|false"
  "Orechiette brócoli|Brócoli, anchoas y ajo confitado|310|2|false"
  "Diavola picante|Salame picante, aceite de chile y mozzarella|300|3|true"
  "Caprichosa mixta|Jamón, champiñones, alcachofas y aceitunas|320|3|true"
  "Siciliana oliva|Anchoas, aceitunas negras y alcaparras|290|3|true"
  "Puttanesca fuerte|Anchoas, alcaparras, aceitunas y ajo|280|3|false"
  "Formaggio quattro|Cuatro quesos artesanales fundidos|340|3|false"
  "Monterey Jack|Carne, queso Monterey y jalapeños|310|4|true"
  "Gaucho criolla|Carne, huevo, lechuga y chimichurri|290|4|true"
  "Campestre ahumada|Carne ahumada, rúcula y queso de cabra|320|4|true"
  "Protein veggie|Medallón de quinoa, hummus y tomate|260|4|false"
  "Doble provolone|Doble carne con provolone gratinado|340|4|false"
  "Peruana quinoa|Quinoa, palta, maíz y aderezo limeño|250|5|true"
  "Thai con pollo|Lechuga, pollo, cilantro y salsa agridulce|270|5|true"
  "Marroquí con cuscús|Cuscús, garbanzos, zanahoria y especias|240|5|true"
  "Bulgur mediterránea|Bulgur, tomate seco y aceitunas|220|5|false"
  "Asia con edamame|Mix asiático, edamame y salsa de sésamo|260|5|false"
  "Dulce leche flan|Flan casero bañado en caramelo|170|6|true"
  "Tarta de manzana|Manzanas al horno con canela y helado|180|6|true"
  "Sambayón casero|Crema batida con vino Marsala y fruta|160|6|true"
  "Pasta frola|Hojaldre con dulce de membrillo|150|6|false"
  "Volcán chocolate|Bizcocho tibio con corazón de chocolate|200|6|false"
)

# Menú mínimo (5 platos) para locales que reciben pedidos seed sin menú propio.
SEED_PLATOS_MENU_MINI=(
  "Chivito al plato|Jamón, queso, huevo frito, lechuga, tomate y papas fritas|480|1|true"
  "Ravioles de ricota|Con salsa fileto y albahaca fresca|340|2|true"
  "Margherita clásica|Salsa de tomate, mozzarella y albahaca|290|3|true"
  "Clásica Sabore|Carne 150 g, lechuga, tomate, cebolla morada y papas|280|4|true"
  "Chocotorta casera|Galletas de chocolate, dulce de leche y crema|180|6|true"
)

# Nombres y apellidos para clientes habilitados extra (modo completo, c-habilitado-2…59).
SEED_NOMBRES_CLIENTES=(
  "Agustina" "Bruno" "Camila" "Diego" "Elena" "Facundo" "Gabriela" "Hernán"
  "Inés" "Joaquín" "Karina" "Leandro" "Mariana" "Nicolás" "Olivia" "Pablo"
  "Renata" "Sebastián" "Teresa" "Ulises" "Valeria" "Walter" "Ximena" "Yamila"
  "Adrián" "Beatriz" "César" "Daniela" "Emilio" "Florencia" "Gonzalo" "Helena"
  "Iván" "Juliana" "Kevin" "Laura" "Matías" "Natalia" "Oscar" "Patricia"
  "Ramiro" "Silvia" "Tomás" "Úrsula" "Víctor" "Wanda" "Xavier" "Yolanda"
  "Zoe" "Alejandro" "Bianca" "Cristian" "Diana" "Esteban" "Fabiana" "Gerardo"
  "Hilda" "Ignacio" "Jimena" "Luciano" "Mónica" "Néstor" "Orlando" "Paula"
)

SEED_APELLIDOS_CLIENTES=(
  "Acosta" "Benítez" "Castro" "Domínguez" "Espinoza" "Ferreira" "Giménez" "Herrera"
  "Iglesias" "Juárez" "Klein" "López" "Méndez" "Núñez" "Olivera" "Pintos"
  "Quintana" "Ramírez" "Silva" "Torres" "Umpierrez" "Viera" "Wagner" "Xavier"
  "Yáñez" "Zavala" "Alonso" "Bentancur" "Correa" "Díaz" "Estévez" "Fagúndez"
  "García" "Hernández" "Ibáñez" "Jorge" "Kruger" "Lama" "Morales" "Navarro"
  "Otegui" "Pérez" "Quiroga" "Rossi" "Suárez" "Trujillo" "Uruguay" "Vázquez"
  "Weiss" "Ximénez" "Yáñez" "Zorrilla" "Arévalo" "Bustamante" "Cabrera" "Delgado"
  "Escobar" "Fernández" "González" "Hurtado" "Ibarra" "Jiménez" "Kogan" "Lavalleja"
)

# Direcciones Montevideo validadas con TomTom: localidad|calle|numero.
# Calle con nombre completo (Calle/Avenida/Boulevard) tal como lo reconoce TomTom.
SEED_DIRECCIONES_MVD=(
  "Centro|Calle Convención|1240" "Centro|Calle Convención|980"
  "Centro|Calle Río Branco|1450"
  "Centro|Calle Salto|980" "Centro|Calle Salto|1150"
  "Centro|Calle Rincón|518" "Centro|Calle Rincón|680"
  "Centro|Calle José Vázquez Ledesma|892" "Centro|Calle José Vázquez Ledesma|1050"
  "Centro|Calle Bartolomé Mitre|1180"
  "Centro|Calle Santiago de Chile|690"
  "Centro|Calle Ejido|1200" "Centro|Calle Ejido|1500" "Centro|Calle Ejido|980"
  "Centro|Calle Mercedes|950" "Centro|Calle Mercedes|1180" "Centro|Calle Mercedes|1320"
  "Cordón|Calle Eduardo Acevedo Díaz|1235" "Cordón|Calle Eduardo Acevedo Díaz|1050"
  "Cordón|Calle Juan Jackson|890"
  "Cordón|Calle Miguelete|1456" "Cordón|Calle Miguelete|1280"
  "Cordón|Calle Arenal Grande|1020"
  "Cordón|Calle Galicia|920" "Cordón|Calle Galicia|1080"
  "Cordón|Avenida Fernández Crespo|1320"
  "Cordón|Calle Constituyente|1220"
  "Pocitos|Avenida Luis Alberto de Herrera|2580" "Pocitos|Avenida Luis Alberto de Herrera|2750"
  "Pocitos|Calle Domingo Sarmiento|2950"
  "Pocitos|Calle José Ellauri|3200"
  "Pocitos|Calle Doctor Juan Paullier|1680" "Pocitos|Calle Doctor Juan Paullier|1820"
  "Pocitos|Calle Doctor José Scoseria|3200"
  "Pocitos|Boulevard España|2550"
  "Pocitos|Calle General Artigas|2100" "Pocitos|Calle 21 de Septiembre|2805"
  "Parque Rodó|Calle Patria|720"
  "Parque Rodó|Calle Maldonado|1720"
  "Parque Rodó|Calle Juan Manuel Blanes|720" "Parque Rodó|Boulevard España|1520"
  "Parque Rodó|Calle General Artigas|1150"
  "Parque Batlle|Avenida Italia|4220"
  "Parque Batlle|Avenida Doctor Francisco Soca|3720"
  "Parque Batlle|Avenida 8 de Octubre|3650"
  "Parque Batlle|Boulevard José Batlle y Ordóñez|2850"
  "Malvín|Avenida Italia|4500"
  "Punta Carretas|Boulevard José Batlle y Ordóñez|2380" "Punta Carretas|Calle José Ellauri|3480"
  "Carrasco|Avenida da Cunha|2180" "Carrasco|Calle María Orticochea|1122"
  "Buceo|Avenida Luis Alberto de Herrera|2990" "Buceo|Calle Saldanha da Gama|3100"
  "Unión|Avenida 8 de Octubre|4100" "Unión|Calle Justicia|1820"
  "Aguada|Avenida Libertador|1520" "Aguada|Calle Guadalupe|2150"
  "Reducto|Avenida Agraciada|4200" "Reducto|Calle Emilio Frugoni|2780"
  "Tres Cruces|Bulevar General Artigas|1825" "Tres Cruces|Avenida 8 de Octubre|3390"
  "La Blanqueada|Avenida 8 de Octubre|2980" "La Blanqueada|Calle Jaime Cibils|2450"
  "Prado|Avenida Millán|4012" "Prado|Calle San José|1280"
  "Cerro|Avenida Carlos María de Pena|5120" "Cerro|Calle Cambres|1890"
  "Paso de la Arena|Av. Giannattasio|8100" "Paso de la Arena|Calle 17|3456"
  "Centro|Calle Landrad|2340"
  "Cordón|Calle Jackson|1180" "Cordón|Calle Durazno|1650"
  "Centro|Calle Ejido|1320" "Centro|Calle Mercedes|1088"
  "Centro|Calle Yi|1232" "Centro|Calle Andes|1290"
  "Centro|Calle Paraguay|1285"
)

# Claves normalizadas (calle|numero) ya reservadas por clientes/locales seed fijos (4+9).
SEED_DIRECCIONES_USADAS=(
  "18 de julio|1360" "colonia|925" "ejido|1414" "andes|1365"
  "bartolomé mitre|1340" "soriano|1056" "andes|1421" "maldonado|1120"
  "julio césar|1425" "soriano|1198" "cerrito|620" "paraguay|1478" "gaboto|1267"
)

SEED_CLIENTES_HABILITADOS_EXTRA=58

# Catálogo declarativo de locales: slug:solicitud:bloqueado:disp:vinculos:quick
# solicitud = pendiente|aprobado|rechazado; bloqueado/disp/vinculos/quick = true|false
SEED_LOCALES=(
  "l-aprobado-hab-disp:aprobado:false:true:true:true"
  "l-aprobado-hab-disp-2:aprobado:false:true:true:true"
  "l-aprobado-hab-disp-3:aprobado:false:true:true:true"
  "l-aprobado-hab-nodisp:aprobado:false:false:true:true"
  "l-aprobado-bloq-nodisp:aprobado:true:false:true:false"
  "l-pendiente-hab-nodisp:pendiente:false:false:false:false"
  "l-pendiente-bloq-nodisp:pendiente:true:false:false:false"
  "l-rechazado-hab-nodisp:rechazado:false:false:false:false"
  "l-rechazado-bloq-nodisp:rechazado:true:false:false:false"
)

# Catálogo declarativo de clientes base: slug:verificado:bloqueado:vinculos:quick
SEED_CLIENTES=(
  "c-habilitado:true:false:true:true"
  "c-noverificado:false:false:false:false"
  "c-bloqueado:true:true:true:false"
  "c-bloqueado-noverificado:false:true:false:false"
)

SEED_PLATOS_DISP_MIN=5

SEED_MOTIVOS_RECLAMO=(
  "El pedido demora mas de lo indicado"
  "Recibi el pedido equivocado"
  "La comida llego fria"
  "Faltaba un item del pedido"
)

SEED_COMENTARIOS_CALIF_CLIENTE=(
  "Excelente comida y muy buena atencion"
  "Muy rico lo recomiendo"
  "Buena atencion y comida muy fresca"
  "Comida correcta aunque la entrega fue algo lenta"
  "Sabores autenticos y porciones generosas"
)
SEED_COMENTARIOS_CALIF_LOCAL=(
  "Cliente puntual y muy amable con el repartidor"
  "Excelente cliente muy educado"
  "Siempre puntual y muy agradable"
  "Buen cliente sin inconvenientes en la entrega"
  "Muy claro con las indicaciones de entrega"
)

SEED_EMAIL_DOMAIN="saborefood.com"
ENV_FILE=""
BASE_URL=""
ADMIN_EMAIL=""
ADMIN_INITIAL_PASSWORD=""
DB_USER=""
DB_NAME=""

TMPDIR_SEED=""
RESULT_FILE=""
HTTP_LAST_BODY=""
LOGIN_LAST_TOKEN=""
SEED_PLATOS_COUNT=0
SEED_PEDIDOS_COUNT=0
SEED_PROMOCIONES_COUNT=0
SEED_FAVORITOS_COUNT=0
QUICK_MODE=""
SEED_PLATOS_IMAGES=()
SEED_PARES_NOMBRE_APELLIDO=()
SEED_DIRS_SHUF=()
SEED_DIRS_SHUF_IDX=0

# ── UI / Progreso ─────────────────────────────────────────────────────

_SPINNER_PID=""
_PASO_ACTUAL=0
_PASO_TOTAL=0

_do_spin() {
  local label="$1" paso="$2" total="$3"
  local i=0
  local -a frames=('⠋' '⠙' '⠹' '⠸' '⠼' '⠴' '⠦' '⠧' '⠇' '⠏')
  while true; do
    printf '\r  \033[36m%s\033[0m  \033[90m[%d/%d]\033[0m  %s\033[K' \
      "${frames[$(( i % 10 ))]}" "$paso" "$total" "$label"
    sleep 0.08
    i=$(( i + 1 ))
  done
}

spinner_start() {
  _do_spin "$1" "$(( _PASO_ACTUAL + 1 ))" "$_PASO_TOTAL" &
  _SPINNER_PID=$!
}

spinner_stop() {
  [[ -n "$_SPINNER_PID" ]] || return 0
  kill "$_SPINNER_PID" 2>/dev/null || true
  wait "$_SPINNER_PID" 2>/dev/null || true
  _SPINNER_PID=""
  printf '\r\033[K'
}

paso_ok() {
  spinner_stop
  _PASO_ACTUAL=$(( _PASO_ACTUAL + 1 ))
  local label="$1" detalle="${2:-}"
  if [[ -n "$detalle" ]]; then
    printf '  \033[32m✓\033[0m  %-46s \033[90m%s\033[0m\n' "$label" "$detalle"
  else
    printf '  \033[32m✓\033[0m  %s\n' "$label"
  fi
}

ui_seccion() {
  printf '\n  \033[1m%s\033[0m\n' "$1"
}

# ──────────────────────────────────────────────────────────────────────

die() {
  spinner_stop
  printf '\n  \033[31m✗\033[0m  %s\n\n' "$*" >&2
  exit 1
}

usage() {
  cat <<'EOF'
Uso: seed.sh --env RUTA_ENV [opciones]

Opciones obligatorias:
  --env RUTA             Ruta al .env del repo (credenciales BD y admin)

Opciones:
  --quick                Seed mínimo: c-habilitado, 3 locales APROBADO+HABILITADO+
                         DISPONIBLE (30 platos c/u) y pedidos solo en locales con vínculos.
                         Ideal para desarrollo rápido.
  --base-url URL         API base (default: APP_BASE_URL del .env o http://localhost:8080)
  --admin-email EMAIL         Admin (default: APP_ADMIN_EMAIL o admin@saborefood.com)
  --admin-initial-password P  Contraseña actual del admin para el primer login
                              (default: APP_ADMIN_INITIAL_PASSWORD o sabore).
                              Tras autenticarse, el script la cambia a Secret1!
                              vía PUT /administradores/yo si aún no lo está.
  --db-container NAME         Contenedor Postgres (default: sabore-db)
  -h, --help             Ayuda
EOF
}

cleanup() {
  spinner_stop
  if [[ -n "$TMPDIR_SEED" && -d "$TMPDIR_SEED" ]]; then
    rm -rf "$TMPDIR_SEED"
  fi
}
trap cleanup EXIT

parse_args() {
  while [[ $# -gt 0 ]]; do
    case "$1" in
      --env)
        ENV_FILE="${2:-}"
        shift 2
        ;;
      --base-url)
        BASE_URL="${2:-}"
        shift 2
        ;;
      --admin-email)
        ADMIN_EMAIL="${2:-}"
        shift 2
        ;;
      --admin-initial-password | --admin-password)
        ADMIN_INITIAL_PASSWORD="${2:-}"
        shift 2
        ;;
      --quick)
        QUICK_MODE=1
        shift
        ;;
      --db-container)
        DB_CONTAINER="${2:-}"
        shift 2
        ;;
      -h | --help)
        usage
        exit 0
        ;;
      *)
        die "Opción desconocida: $1"
        ;;
    esac
  done
  [[ -n "$ENV_FILE" ]] || die "Falta --env"
  [[ -f "$ENV_FILE" ]] || die "No existe el archivo .env: $ENV_FILE"
}

env_get() {
  local key="$1"
  local default="${2:-}"
  local line
  line="$(grep -E "^${key}=" "$ENV_FILE" | tail -1 || true)"
  if [[ -z "$line" ]]; then
    echo "$default"
    return
  fi
  local val="${line#*=}"
  val="${val%\"}"
  val="${val#\"}"
  val="${val%\'}"
  val="${val#\'}"
  echo "$val"
}

load_config() {
  BASE_URL="${BASE_URL:-$(env_get APP_BASE_URL http://localhost:8080)}"
  BASE_URL="${BASE_URL%/}"

  DB_USER="$(env_get SPRING_DATASOURCE_USERNAME "$(env_get POSTGRES_USER sabore_db)")"
  DB_NAME="$(env_get POSTGRES_DB "$(env_get SPRING_DATASOURCE_URL jdbc:postgresql://localhost:5432/sabore | sed -n 's|.*/\([^/?]*\).*|\1|p')")"
  [[ -z "$DB_NAME" ]] && DB_NAME="sabore"

  ADMIN_EMAIL="${ADMIN_EMAIL:-$(env_get APP_ADMIN_EMAIL admin@saborefood.com)}"
  ADMIN_INITIAL_PASSWORD="${ADMIN_INITIAL_PASSWORD:-$(env_get APP_ADMIN_INITIAL_PASSWORD sabore)}"
  ADMIN_EMAIL="$(echo "$ADMIN_EMAIL" | tr '[:upper:]' '[:lower:]' | xargs)"
}

require_commands() {
  local -a faltantes=()
  local cmd
  for cmd in curl docker mktemp cksum awk sed find grep tr; do
    command -v "$cmd" >/dev/null 2>&1 || faltantes+=("$cmd")
  done
  if [[ ${#faltantes[@]} -gt 0 ]]; then
    printf '\n  \033[31m✗\033[0m  Dependencias faltantes: %s\n\n' "${faltantes[*]}" >&2
    exit 1
  fi
}

require_docker_running() {
  if ! docker info >/dev/null 2>&1; then
    die "Docker no está corriendo. Iniciá el daemon de Docker antes de ejecutar el seed."
  fi
  docker ps --format '{{.Names}}' | grep -qx "$DB_CONTAINER" \
    || die "El contenedor $DB_CONTAINER no está corriendo. Levantá docker compose."
}

psql_query() {
  docker exec "$DB_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -t -A -v ON_ERROR_STOP=1 -c "$1"
}

sql_escape() {
  echo "${1//\'/\'\'}"
}

json_escape() {
  local s="$1"
  s="${s//\\/\\\\}"
  s="${s//\"/\\\"}"
  echo "$s"
}

url_encode() {
  local s="$1" out="" i c hex
  for ((i = 0; i < ${#s}; i++)); do
    c="${s:i:1}"
    case "$c" in
      [a-zA-Z0-9.~_-]) out+="$c" ;;
      *)
        printf -v hex '%%%02X' "'$c"
        out+="$hex"
        ;;
    esac
  done
  echo "$out"
}

json_field() {
  local json="$1"
  local field="$2"
  echo "$json" | sed -n "s/.*\"${field}\":\"\\([^\"]*\\)\".*/\\1/p" | head -1
}

json_num_field() {
  local json="$1"
  local field="$2"
  echo "$json" | sed -n "s/.*\"${field}\":\([0-9][0-9]*\).*/\1/p" | head -1
}

json_page_first_id() {
  local json="$1"
  echo "$json" | sed -n 's/.*"content":\[{"id":\([0-9][0-9]*\).*/\1/p' | head -1
}

problem_detail() {
  local body="$1"
  local detail title
  detail="$(json_field "$body" "detail")"
  title="$(json_field "$body" "title")"
  if [[ -n "$detail" ]]; then
    echo "$detail"
  elif [[ -n "$title" ]]; then
    echo "$title"
  else
    echo "$body"
  fi
}

_TOMTOM_SIN_CREDITOS_CACHE=""

tomtom_sin_creditos() {
  local key query body
  if [[ "$_TOMTOM_SIN_CREDITOS_CACHE" == "si" ]]; then
    return 0
  fi
  if [[ "$_TOMTOM_SIN_CREDITOS_CACHE" == "no" ]]; then
    return 1
  fi
  key="$(env_get APP_TOMTOM_API_KEY "")"
  if [[ -z "$key" ]]; then
    _TOMTOM_SIN_CREDITOS_CACHE="no"
    return 1
  fi
  query="$(url_encode "18 de Julio 1360, Montevideo, Uruguay")"
  body="$(MSYS_NO_PATHCONV=1 curl -sS --max-time 15 \
    "https://api.tomtom.com/search/2/geocode/${query}.json?key=${key}&countrySet=UY&limit=1" \
    2>/dev/null || true)"
  if [[ "$body" == *InsufficientFunds* ]]; then
    _TOMTOM_SIN_CREDITOS_CACHE="si"
    return 0
  fi
  _TOMTOM_SIN_CREDITOS_CACHE="no"
  return 1
}

texto_tomtom_sin_creditos() {
  cat <<'EOF'
TomTom Search API sin créditos (respuesta InsufficientFunds).
La API geocodifica cada dirección al registrar; sin créditos devuelve HTTP 422
«La dirección no fue encontrada» aunque la calle sea válida.

Qué podés hacer:
  · Renovar o ampliar el plan en https://developer.tomtom.com/user/me/apps
  · Verificar que APP_TOMTOM_API_KEY en el .env de la API tenga cuota disponible
  · Revisar en los logs de sabore-app la respuesta JSON de TomTom si el fallo persiste
EOF
}

die_fallo_registro_direccion() {
  local operacion="$1"
  local detalle
  detalle="$(problem_detail "$HTTP_LAST_BODY")"
  if registro_fallo_es_direccion && tomtom_sin_creditos; then
    die "${operacion} → ${detalle}

$(texto_tomtom_sin_creditos)"
  fi
  die "${operacion} → ${detalle}"
}

assert_creditos_tomtom() {
  if tomtom_sin_creditos; then
    die "TomTom Search API sin créditos. Abortando seed antes de registrar usuarios.

$(texto_tomtom_sin_creditos)"
  fi
}

build_email() {
  echo "${1}@${SEED_EMAIL_DOMAIN}"
}

seed_email_namespace() {
  echo "$SEED_EMAIL_DOMAIN"
}

# ── Catálogo seed (SEED_LOCALES / SEED_CLIENTES) ────────────────────

seed_local_entry() {
  local slug="$1" entry s
  for entry in "${SEED_LOCALES[@]}"; do
    IFS=: read -r s _ _ _ _ _ <<<"$entry"
    if [[ "$s" == "$slug" ]]; then
      echo "$entry"
      return 0
    fi
  done
  die "Local no definido en SEED_LOCALES: $slug"
}

seed_local_field() {
  local slug="$1" field="$2" entry
  local s solicitud bloqueado disp vinculos quick
  entry="$(seed_local_entry "$slug")"
  IFS=: read -r s solicitud bloqueado disp vinculos quick <<<"$entry"
  case "$field" in
    solicitud) echo "$solicitud" ;;
    bloqueado) echo "$bloqueado" ;;
    disp) echo "$disp" ;;
    vinculos) echo "$vinculos" ;;
    quick) echo "$quick" ;;
    *) die "Campo de local desconocido: $field" ;;
  esac
}

seed_cliente_entry() {
  local slug="$1" entry s
  for entry in "${SEED_CLIENTES[@]}"; do
    IFS=: read -r s _ _ _ _ <<<"$entry"
    if [[ "$s" == "$slug" ]]; then
      echo "$entry"
      return 0
    fi
  done
  return 1
}

seed_cliente_field() {
  local slug="$1" field="$2" entry
  local s verificado bloqueado vinculos quick
  if [[ "$slug" =~ ^c-habilitado-[0-9]+$ ]]; then
    verificado=true
    bloqueado=false
    vinculos=true
    quick=false
  else
    entry="$(seed_cliente_entry "$slug")" || die "Cliente no definido en SEED_CLIENTES: $slug"
    IFS=: read -r s verificado bloqueado vinculos quick <<<"$entry"
  fi
  case "$field" in
    verificado) echo "$verificado" ;;
    bloqueado) echo "$bloqueado" ;;
    vinculos) echo "$vinculos" ;;
    quick) echo "$quick" ;;
    *) die "Campo de cliente desconocido: $field" ;;
  esac
}

seed_locales_catalog() {
  local entry slug quick_flag
  for entry in "${SEED_LOCALES[@]}"; do
    IFS=: read -r slug _ _ _ _ quick_flag <<<"$entry"
    if [[ -n "$QUICK_MODE" ]]; then
      [[ "$quick_flag" == "true" ]] && echo "$slug"
    else
      echo "$slug"
    fi
  done
}

seed_clientes_catalog() {
  local entry slug quick_flag
  for entry in "${SEED_CLIENTES[@]}"; do
    IFS=: read -r slug _ _ _ quick_flag <<<"$entry"
    if [[ -n "$QUICK_MODE" ]]; then
      [[ "$quick_flag" == "true" ]] && echo "$slug"
    else
      echo "$slug"
    fi
  done
  if [[ -z "$QUICK_MODE" ]]; then
    local i
    for i in $(seq 2 $((SEED_CLIENTES_HABILITADOS_EXTRA + 1))); do
      echo "c-habilitado-${i}"
    done
  fi
}

locales_pedidos_seed() {
  local entry slug vinculos quick_flag
  for entry in "${SEED_LOCALES[@]}"; do
    IFS=: read -r slug _ _ _ vinculos quick_flag <<<"$entry"
    [[ "$vinculos" == "true" ]] || continue
    if [[ -n "$QUICK_MODE" ]]; then
      [[ "$quick_flag" == "true" ]] || continue
    fi
    echo "$slug"
  done
}

clientes_con_pedidos_seed() {
  local slug
  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    [[ "$(seed_cliente_field "$slug" verificado)" == "true" ]] || continue
    [[ "$(seed_cliente_field "$slug" vinculos)" == "true" ]] || continue
    build_email "$slug"
  done < <(seed_clientes_catalog)
}

hash_num() {
  echo -n "$1" | cksum | awk '{print $1}'
}

SAMPLE_RESULT=()

clientes_con_al_menos_un_pedido() {
  local email count esc
  while IFS= read -r email; do
    [[ -z "$email" ]] && continue
    esc="$(sql_escape "$email")"
    count="$(psql_query "SELECT COUNT(*) FROM pedidos WHERE cliente_id = (
      SELECT id FROM usuarios WHERE email = '${esc}'
    );")"
    [[ "${count:-0}" -gt 0 ]] && echo "$email"
  done < <(clientes_con_pedidos_seed)
}

cantidad_pedidos_par() {
  local slug_cli="$1" slug_loc="$2"
  echo $(( $(hash_num "${slug_cli}:${slug_loc}") % 9 ))
}

pedido_estado_sql() {
  psql_query "SELECT estado_pedido FROM pedidos WHERE id = ${1};"
}

par_key() {
  echo "${1}|${2}"
}

platos_pedidos_cliente_sql() {
  local email="$1" esc
  esc="$(sql_escape "$email")"
  psql_query "SELECT DISTINCT ip.plato_id FROM items_pedido ip
    JOIN pedidos p ON p.id = ip.pedido_id
    JOIN usuarios u ON u.id = p.cliente_id
    WHERE u.email = '${esc}'
    ORDER BY ip.plato_id;"
}

pedidos_reclamables_cliente_sql() {
  local email="$1" esc
  esc="$(sql_escape "$email")"
  psql_query "SELECT p.id FROM pedidos p
    JOIN usuarios u ON u.id = p.cliente_id
    WHERE u.email = '${esc}'
      AND p.estado_pedido IN ('EN_ESPERA', 'ENVIADO', 'ENTREGADO')
      AND NOT EXISTS (
        SELECT 1 FROM reclamos r
        WHERE r.pedido_id = p.id AND r.cliente_id = p.cliente_id
      )
    ORDER BY p.id;"
}

sample_n_deterministic() {
  local -n _src=$1
  local n="$2" seed_key="$3"
  local total="${#_src[@]}" take score id scored_line
  SAMPLE_RESULT=()
  [[ "$total" -eq 0 ]] && return 0
  take="$n"
  (( take > total )) && take="$total"
  local -a scored=()
  for id in "${_src[@]}"; do
    score="$(hash_num "${seed_key}:${id}")"
    scored+=("${score}:${id}")
  done
  mapfile -t scored < <(printf '%s\n' "${scored[@]}" | sort -t: -k1,1n)
  local i
  for ((i = 0; i < take; i++)); do
    scored_line="${scored[$i]}"
    SAMPLE_RESULT+=("${scored_line##*:}")
  done
}

pares_cliente_local_con_pedidos_sql() {
  local -a slugs
  local slug email esc in_list=""
  mapfile -t slugs < <(locales_pedidos_seed)
  for slug in "${slugs[@]}"; do
    [[ -z "$slug" ]] && continue
    email="$(build_email "$slug")"
    esc="$(sql_escape "$email")"
    if [[ -z "$in_list" ]]; then
      in_list="'${esc}'"
    else
      in_list="${in_list}, '${esc}'"
    fi
  done
  [[ -n "$in_list" ]] || return 0
  psql_query "SELECT cu.email, lu.email, lu.id, cu.id
    FROM pedidos p
    JOIN usuarios cu ON cu.id = p.cliente_id
    JOIN usuarios lu ON lu.id = p.local_id
    WHERE lu.email IN (${in_list})
    GROUP BY cu.email, lu.email, lu.id, cu.id
    ORDER BY cu.email, lu.email;"
}

asegurar_pedido_entregado_par() {
  local email_cli="$1" email_local="$2"
  local esc_cli esc_loc pedido_id
  esc_cli="$(sql_escape "$email_cli")"
  esc_loc="$(sql_escape "$email_local")"
  pedido_id="$(psql_query "SELECT p.id FROM pedidos p
    JOIN usuarios cu ON cu.id = p.cliente_id
    JOIN usuarios lu ON lu.id = p.local_id
    WHERE cu.email = '${esc_cli}' AND lu.email = '${esc_loc}'
      AND p.estado_pedido = 'ENTREGADO'
    LIMIT 1;")"
  [[ -n "$pedido_id" ]] && return 0
  pedido_id="$(psql_query "SELECT p.id FROM pedidos p
    JOIN usuarios cu ON cu.id = p.cliente_id
    JOIN usuarios lu ON lu.id = p.local_id
    WHERE cu.email = '${esc_cli}' AND lu.email = '${esc_loc}'
    ORDER BY p.id LIMIT 1;")"
  [[ -n "$pedido_id" ]] || die "Sin pedido para calificar: ${email_cli} en ${email_local}"
  local estado token_local token_cli
  estado="$(psql_query "SELECT estado_pedido FROM pedidos WHERE id = ${pedido_id};")"
  login "/login-local" "$email_local"
  token_local="$LOGIN_LAST_TOKEN"
  login "/login" "$email_cli"
  token_cli="$LOGIN_LAST_TOKEN"
  case "$estado" in
    EN_ESPERA)
      accept_pedido "$token_local" "$pedido_id" 30
      confirmar_entrega_pedido "$token_cli" "$pedido_id"
      ;;
    ENVIADO) confirmar_entrega_pedido "$token_cli" "$pedido_id" ;;
    ENTREGADO) ;;
    *) die "Estado inesperado para entrega (${estado}): pedido ${pedido_id}" ;;
  esac
}

puntaje_calificacion_seed() {
  local email_cli="$1" email_local="$2" rol="$3"
  local h
  h="$(hash_num "${email_cli}:${email_local}:${rol}")"
  echo $(( 3 + h % 3 ))
}

comentario_calificacion_seed() {
  local email_cli="$1" email_local="$2" rol="$3"
  local -a pool h idx
  if [[ "$rol" == "cliente" ]]; then
    pool=("${SEED_COMENTARIOS_CALIF_CLIENTE[@]}")
  else
    pool=("${SEED_COMENTARIOS_CALIF_LOCAL[@]}")
  fi
  h="$(hash_num "${email_cli}:${email_local}:${rol}:comentario")"
  idx=$(( h % ${#pool[@]} ))
  echo "${pool[$idx]}"
}

ci_from_slug() {
  local slug="$1"
  local h
  h="$(hash_num "$(seed_email_namespace):${slug}")"
  echo $((10000000 + h % 89999999))
}

rut_from_slug() {
  local slug="$1"
  local h
  h="$(hash_num "$(seed_email_namespace):${slug}")"
  printf "%012d" $((200000000000 + h % 799999999999))
}

nombre_local_por_slug() {
  case "$1" in
    l-pendiente-hab-nodisp) echo "El Fogón Criollo" ;;
    l-pendiente-bloq-nodisp) echo "Parrilla Don Horacio" ;;
    l-rechazado-hab-nodisp) echo "Sushi del Puerto" ;;
    l-rechazado-bloq-nodisp) echo "Empanadas del Sur" ;;
    l-aprobado-hab-disp) echo "Chivito y Cía" ;;
    l-aprobado-hab-nodisp) echo "La Cocina de Ana" ;;
    l-aprobado-bloq-nodisp) echo "Rincón Vegano" ;;
    l-aprobado-hab-disp-2) echo "Don Bistró" ;;
    l-aprobado-hab-disp-3) echo "Sabores del Río" ;;
    *) die "Nombre seed no definido para local: $1" ;;
  esac
}

direccion_local_por_slug() {
  case "$1" in
    l-pendiente-hab-nodisp) echo "Soriano|1198" ;;
    l-pendiente-bloq-nodisp) echo "Cerrito|620" ;;
    l-rechazado-hab-nodisp) echo "Paraguay|1478" ;;
    l-rechazado-bloq-nodisp) echo "Gaboto|1267" ;;
    l-aprobado-hab-disp) echo "Bartolomé Mitre|1340" ;;
    l-aprobado-hab-disp-2) echo "Soriano|1056" ;;
    l-aprobado-hab-disp-3) echo "Andes|1421" ;;
    l-aprobado-hab-nodisp) echo "Maldonado|1120" ;;
    l-aprobado-bloq-nodisp) echo "Julio César|1425" ;;
    *) die "Dirección seed no definida para local: $1" ;;
  esac
}

direccion_cliente_por_slug() {
  case "$1" in
    c-habilitado) echo "18 de Julio|1360" ;;
    c-noverificado) echo "Colonia|925" ;;
    c-bloqueado) echo "Ejido|1414" ;;
    c-bloqueado-noverificado) echo "Andes|1365" ;;
    *) die "Dirección seed no definida para cliente: $1" ;;
  esac
}

nombre_apellido_cliente_por_slug() {
  case "$1" in
    c-habilitado) echo "Lucas|Fernandez" ;;
    c-noverificado) echo "Valentina|Rodriguez" ;;
    c-bloqueado) echo "Martin|Gonzalez" ;;
    c-bloqueado-noverificado) echo "Sofia|Pereira" ;;
    *) die "Nombre seed no definido para cliente: $1" ;;
  esac
}

load_plato_images() {
  mapfile -t SEED_PLATOS_IMAGES < <(find "$SEED_PLATOS_DIR" -maxdepth 1 -name '*.jpg' | sort)
  [[ ${#SEED_PLATOS_IMAGES[@]} -gt 0 ]] || die "No hay imágenes en ${SEED_PLATOS_DIR}"
}

random_plato_image() {
  echo "${SEED_PLATOS_IMAGES[$(( RANDOM % ${#SEED_PLATOS_IMAGES[@]} ))]}"
}

slug_safe() {
  echo "${1//-/}"
}

uppercase() {
  echo "$1" | tr '[:lower:]' '[:upper:]'
}

append_result() {
  local email="$1" rol="$2" estado="$3" verificado="$4" solicitud="$5" habilitado="$6" disponible="$7" platos="$8" promociones="$9"
  printf '%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\n' \
    "$email" "$rol" "$estado" "$verificado" "$solicitud" "$habilitado" "$disponible" "$platos" "$promociones" >>"$RESULT_FILE"
}

result_set_fields() {
  local email="$1"
  shift
  local tmp line email_col patch field val idx
  local -a cols
  tmp="$(mktemp "$TMPDIR_SEED/result.XXXXXX")"
  while IFS=$'\t' read -r line; do
    email_col="${line%%$'\t'*}"
    if [[ "$email_col" == "$email" ]]; then
      IFS=$'\t' read -ra cols <<<"$line"
      for patch in "$@"; do
        field="${patch%%=*}"
        val="${patch#*=}"
        case "$field" in
          estado) idx=2 ;;
          verificado) idx=3 ;;
          solicitud) idx=4 ;;
          habilitado) idx=5 ;;
          disponible) idx=6 ;;
          platos) idx=7 ;;
          promociones) idx=8 ;;
          *) die "Campo de reporte desconocido: ${field}" ;;
        esac
        cols[$idx]="$val"
      done
      line="$(IFS=$'\t'; echo "${cols[*]}")"
    fi
    printf '%s\n' "$line" >>"$tmp"
  done <"$RESULT_FILE"
  mv "$tmp" "$RESULT_FILE"
}

http_request() {
  local method="$1"
  local path="$2"
  local expected="${3:-200}"
  local token="${4:-}"
  local body_file="${5:-}"
  local content_type="${6:-application/json}"
  local query="${7:-}"
  local imagen_file="${8:-}"

  local url="${BASE_URL}${path}"
  [[ -n "$query" ]] && url="${url}?${query}"

  local curl_args=(-sS -w "\n%{http_code}" -X "$method" "$url")
  [[ -n "$token" ]] && curl_args+=(-H "Authorization: Bearer $token")

  if [[ -n "$body_file" ]]; then
    if [[ "$content_type" == multipart* ]]; then
      curl_args+=(-F "datos=@${body_file};type=application/json")
      [[ -n "$imagen_file" ]] && curl_args+=(-F "imagen=@${imagen_file};type=image/jpeg")
    else
      curl_args+=(-H "Content-Type: $content_type" -d @"$body_file")
    fi
  fi

  local response http_code body
  response="$(MSYS_NO_PATHCONV=1 curl "${curl_args[@]}")"
  http_code="${response##*$'\n'}"
  body="${response%$'\n'$http_code}"

  local -a expected_codes=()
  IFS=',' read -ra expected_codes <<<"$expected"
  local ok=0 code
  for code in "${expected_codes[@]}"; do
    if [[ "$http_code" == "$code" ]]; then
      ok=1
      break
    fi
  done
  if [[ "$ok" -eq 0 ]]; then
    die "$method $path → HTTP $http_code: $(problem_detail "$body")"
  fi
  HTTP_LAST_BODY="$body"
  echo "$body"
}

write_login_json() {
  local file="$1"
  local email="$2"
  local password="$3"
  cat >"$file" <<EOF
{"email":"$(json_escape "$email")","password":"$(json_escape "$password")"}
EOF
}

try_login_with_password() {
  local path="$1"
  local email="$2"
  local password="$3"
  local tmp url response http_code body token
  tmp="$(mktemp "$TMPDIR_SEED/trylogin.XXXXXX")"
  write_login_json "$tmp" "$email" "$password"
  url="${BASE_URL}${path}"
  response="$(MSYS_NO_PATHCONV=1 curl -sS -w "\n%{http_code}" -X POST "$url" \
    -H "Content-Type: application/json" -d @"$tmp")"
  http_code="${response##*$'\n'}"
  body="${response%$'\n'$http_code}"
  if [[ "$http_code" != "200" ]]; then
    return 1
  fi
  HTTP_LAST_BODY="$body"
  token="$(json_field "$body" "accessToken")"
  [[ -n "$token" ]] || return 1
  LOGIN_LAST_TOKEN="$token"
  return 0
}

login_with_password() {
  local path="$1"
  local email="$2"
  local password="$3"
  local token
  try_login_with_password "$path" "$email" "$password" \
    || die "Login fallido para $email"
  token="$(json_field "$HTTP_LAST_BODY" "accessToken")"
  LOGIN_LAST_TOKEN="$token"
}

login() {
  login_with_password "$1" "$2" "$PASSWORD"
}

ensure_admin_session() {
  local tmp
  if try_login_with_password "/login-admin" "$ADMIN_EMAIL" "$PASSWORD"; then
    ADMIN_TOKEN="$LOGIN_LAST_TOKEN"
    return
  fi

  login_with_password "/login-admin" "$ADMIN_EMAIL" "$ADMIN_INITIAL_PASSWORD"
  ADMIN_TOKEN="$LOGIN_LAST_TOKEN"

  tmp="$(mktemp "$TMPDIR_SEED/admin-pass.XXXXXX.json")"
  cat >"$tmp" <<EOF
{"password":"$(json_escape "$PASSWORD")"}
EOF
  http_request PUT "/administradores/yo" "200" "$ADMIN_TOKEN" "$tmp" >/dev/null

  login_with_password "/login-admin" "$ADMIN_EMAIL" "$PASSWORD"
  ADMIN_TOKEN="$LOGIN_LAST_TOKEN"
}

registrar_cliente() {
  try_registrar_cliente "$@" \
    || die_fallo_registro_direccion "POST /registrar-cliente"
}

try_registrar_cliente() {
  local email="$1"
  local nombre="$2"
  local apellido="$3"
  local ci="$4"
  local calle="$5"
  local numero="$6"
  local localidad="${7:-Centro}"
  local fecha_nac="${8:-15/05/1990}"
  local tmp url response http_code body
  tmp="$(mktemp "$TMPDIR_SEED/cliente.XXXXXX.json")"
  cat >"$tmp" <<EOF
{
  "email": "$(json_escape "$email")",
  "password": "$(json_escape "$PASSWORD")",
  "nombre": "$(json_escape "$nombre")",
  "apellido": "$(json_escape "$apellido")",
  "ci": ${ci},
  "direccion": {
    "departamento": "MONTEVIDEO",
    "localidad": "$(json_escape "$localidad")",
    "calle": "$(json_escape "$calle")",
    "numero": ${numero},
    "apto": 1
  },
  "fechaNacimiento": "$(json_escape "$fecha_nac")"
}
EOF
  url="${BASE_URL}/registrar-cliente"
  response="$(MSYS_NO_PATHCONV=1 curl -sS -w "\n%{http_code}" -X POST "$url" \
    -F "datos=@${tmp};type=application/json" \
    -F "imagen=@${SEED_AVATARES_DIR}/avatar-cliente.jpg;type=image/jpeg")"
  http_code="${response##*$'\n'}"
  body="${response%$'\n'$http_code}"
  if [[ "$http_code" != "200" ]]; then
    HTTP_LAST_BODY="$body"
    return 1
  fi
  HTTP_LAST_BODY="$body"
  return 0
}

registrar_local() {
  try_registrar_local "$@" \
    || die_fallo_registro_direccion "POST /registrar-local"
}

try_registrar_local() {
  local email="$1"
  local slug="$2"
  local rut="$3"
  local calle="$4"
  local numero="$5"
  local nombre razon tmp url response http_code body rango_km
  nombre="$(nombre_local_por_slug "$slug")"
  razon="${nombre} SRL"
  rango_km=$(( 5 + RANDOM % 6 ))
  tmp="$(mktemp "$TMPDIR_SEED/local.XXXXXX.json")"
  cat >"$tmp" <<EOF
{
  "email": "$(json_escape "$email")",
  "password": "$(json_escape "$PASSWORD")",
  "nombre": "$(json_escape "$nombre")",
  "direccion": {
    "departamento": "MONTEVIDEO",
    "localidad": "Centro",
    "calle": "$(json_escape "$calle")",
    "numero": ${numero},
    "apto": 1
  },
  "razonSocial": "$(json_escape "$razon")",
  "rut": "${rut}",
  "nombreBanco": "BROU",
  "cuentaBancaria": "1234567890",
  "metodosDePago": ["DEBITO", "CREDITO", "EFECTIVO", "MERCADO_PAGO"],
  "rangoKM": ${rango_km},
  "precioKM": 25.5,
  "descripcion": "Descripcion gastronomica de prueba para ${slug}"
}
EOF
  url="${BASE_URL}/registrar-local"
  response="$(MSYS_NO_PATHCONV=1 curl -sS -w "\n%{http_code}" -X POST "$url" \
    -F "datos=@${tmp};type=application/json" \
    -F "imagen=@${SEED_AVATARES_DIR}/avatar-local.jpg;type=image/jpeg")"
  http_code="${response##*$'\n'}"
  body="${response%$'\n'$http_code}"
  if [[ "$http_code" != "200" ]]; then
    HTTP_LAST_BODY="$body"
    return 1
  fi
  HTTP_LAST_BODY="$body"
  return 0
}

usuario_id_por_email() {
  local rol="$1"
  local email="$2"
  local path encoded body id
  case "$rol" in
    CLIENTE) path="/administradores/clientes" ;;
    LOCAL) path="/administradores/locales" ;;
    *) die "Rol inválido para búsqueda admin: $rol" ;;
  esac
  encoded="$(url_encode "$email")"
  body="$(http_request GET "$path" "200" "$ADMIN_TOKEN" "" "application/json" \
    "email=${encoded}&size=1&incluirFoto=false")"
  id="$(json_page_first_id "$body")"
  [[ -n "$id" ]] || die "No se encontró usuario $rol con email $email en listado admin"
  echo "$id"
}

bloquear_usuario() {
  local rol="$1"
  local email="$2"
  local id
  id="$(usuario_id_por_email "$rol" "$email")"
  http_request PUT "/administradores/usuarios/${id}/bloquear" "200" "$ADMIN_TOKEN" "" \
    "application/json" "incluirFoto=false" >/dev/null
}

desbloquear_usuario() {
  local rol="$1"
  local email="$2"
  local id
  id="$(usuario_id_por_email "$rol" "$email")"
  http_request PUT "/administradores/usuarios/${id}/desbloquear" "200" "$ADMIN_TOKEN" "" \
    "application/json" "incluirFoto=false" >/dev/null
}

json_solicitud_id_por_email() {
  local json="$1" target="$2"
  local esc chunk id found
  esc="$(json_escape "$target")"
  json="${json#[}"
  json="${json%]}"
  json="${json//\},\{/\}\n\{}"
  while IFS= read -r chunk; do
    [[ -z "$chunk" ]] && continue
    found="$(echo "$chunk" | sed -n "s/.*\"email\":\"${esc}\".*/1/p")"
    if [[ "$found" == "1" ]]; then
      id="$(json_num_field "$chunk" "id")"
      [[ -n "$id" ]] && echo "$id" && return 0
    fi
  done <<<"$json"
  return 1
}

codigo_verificacion_cliente() {
  local email="$1" esc
  esc="$(sql_escape "$email")"
  psql_query "SELECT cv.token FROM codigo_verificacion cv
    JOIN usuarios u ON cv.usuario_id = u.id
    WHERE u.email = '${esc}';"
}

verificar_cliente_api() {
  local email="$1" codigo tmp
  codigo="$(codigo_verificacion_cliente "$email")"
  [[ -n "$codigo" ]] || die "No hay código de verificación para $email"
  tmp="$(mktemp "$TMPDIR_SEED/verificar.XXXXXX.json")"
  cat >"$tmp" <<EOF
{"email":"$(json_escape "$email")","codigo":"$(json_escape "$codigo")"}
EOF
  http_request POST "/verificar-usuario" "200" "" "$tmp" >/dev/null
}

resolver_solicitud_api() {
  local email="$1" body id
  body="$(http_request GET "/locales/solicitudes" "200" "$ADMIN_TOKEN" "" "application/json" \
    "estado=PENDIENTE")"
  id="$(json_solicitud_id_por_email "$body" "$email")"
  [[ -n "$id" ]] || die "No se encontró solicitud PENDIENTE para $email"
  echo "$id"
}

accept_pedido() {
  local token_local="$1" pedido_id="$2" demora="${3:-30}"
  http_request POST "/locales/yo/pedidos/${pedido_id}/accept" "200" "$token_local" "" \
    "application/json" "demoraEstimada=${demora}" >/dev/null
}

confirmar_entrega_pedido() {
  local token_cliente="$1" pedido_id="$2"
  http_request POST "/clientes/yo/pedidos/${pedido_id}/confirmar-entrega" "200" "$token_cliente" \
    >/dev/null
}

crear_plato() {
  local local_token="$1"
  local nombre="$2"
  local descripcion="$3"
  local precio="$4"
  local disponible="$5"
  local categoria_id="${6:-1}"
  local imagen tmp
  imagen="$(random_plato_image)"
  tmp="$(mktemp "$TMPDIR_SEED/plato.XXXXXX.json")"
  cat >"$tmp" <<EOF
{
  "nombre": "$(json_escape "$nombre")",
  "descripcion": "$(json_escape "$descripcion")",
  "precio": ${precio},
  "estaDisponible": ${disponible},
  "categoriaIds": [${categoria_id}]
}
EOF
  http_request POST "/locales/yo/platos" "201" "$local_token" "$tmp" "multipart" "" "$imagen" >/dev/null
}

DIAS_SEMANA_PROMO=(LUNES MARTES MIERCOLES JUEVES VIERNES SABADO DOMINGO)

random_fecha_jun_2026() {
  printf '%02d/06/2026' $(( 1 + RANDOM % 30 ))
}

random_fecha_ago_2026() {
  printf '%02d/08/2026' $(( 1 + RANDOM % 31 ))
}

random_dia_aplica_json() {
  if [[ $(( RANDOM % 3 )) -eq 0 ]]; then
    echo "null"
  else
    echo "\"${DIAS_SEMANA_PROMO[$(( RANDOM % 7 ))]}\""
  fi
}

crear_promocion_api() {
  local token="$1" fecha_inicio="$2" fecha_fin="$3" dia_json="$4" porcentaje="$5"
  local tmp body
  tmp="$(mktemp "$TMPDIR_SEED/promocion.XXXXXX.json")"
  cat >"$tmp" <<EOF
{"fechaInicio":"${fecha_inicio}","fechaFin":"${fecha_fin}","diaAplica":${dia_json},"porcentajeDescuento":${porcentaje}}
EOF
  body="$(http_request POST "/locales/yo/promociones" "201" "$token" "$tmp")"
  json_num_field "$body" "id"
}

asociar_promocion_a_plato() {
  local token="$1" plato_id="$2" promocion_id="$3"
  local tmp
  tmp="$(mktemp "$TMPDIR_SEED/plato-promo.XXXXXX.json")"
  cat >"$tmp" <<EOF
{"promocionIds":[${promocion_id}]}
EOF
  http_request PUT "/locales/yo/platos/${plato_id}" "200" "$token" "$tmp" "multipart" >/dev/null
}

seed_promociones_local() {
  local local_token="$1"
  local n plato_id promo_id fecha_ini fecha_fin dia pct
  SEED_PROMOCIONES_COUNT=0
  for ((n = 0; n < 5; n++)); do
    plato_id="$(platos_disponibles_ids "$local_token" "$n")"
    fecha_ini="$(random_fecha_jun_2026)"
    fecha_fin="$(random_fecha_ago_2026)"
    dia="$(random_dia_aplica_json)"
    pct=$(( 5 + RANDOM % 46 ))
    promo_id="$(crear_promocion_api "$local_token" "$fecha_ini" "$fecha_fin" "$dia" "$pct")"
    asociar_promocion_a_plato "$local_token" "$plato_id" "$promo_id"
    SEED_PROMOCIONES_COUNT=$(( SEED_PROMOCIONES_COUNT + 1 ))
  done
}

contar_promociones_local() {
  local email="$1" esc
  esc="$(sql_escape "$email")"
  psql_query "SELECT COUNT(*) FROM promociones WHERE local_id = (
    SELECT id FROM usuarios WHERE email = '${esc}'
  );"
}

crear_pedido_api() {
  local token="$1" local_id="$2" plato_id="$3" metodo="$4" propina="${5:-}"
  local tmp body propina_json=""
  if [[ -n "$propina" && "$propina" != "0" ]]; then
    propina_json=",\"propina\":${propina}"
  fi
  tmp="$(mktemp "$TMPDIR_SEED/pedido.XXXXXX.json")"
  cat >"$tmp" <<EOF
{"localId":${local_id},"metodoPago":"${metodo}"${propina_json},"items":[{"platoId":${plato_id},"cantidad":1}]}
EOF
  body="$(http_request POST "/clientes/yo/pedidos" "201" "$token" "$tmp")"
  json_num_field "$body" "pedidoId"
}

calificar_local_api() {
  local token_cli="$1" local_id="$2" puntaje="$3" comentario="$4" tmp
  tmp="$(mktemp "$TMPDIR_SEED/calif-local.XXXXXX.json")"
  printf '{"puntaje":%s,"comentario":"%s"}' "$puntaje" "$(json_escape "$comentario")" >"$tmp"
  http_request POST "/calificacion/local/${local_id}" "200" "$token_cli" "$tmp" >/dev/null
}

calificar_cliente_api() {
  local token_local="$1" cliente_id="$2" puntaje="$3" comentario="$4" tmp
  tmp="$(mktemp "$TMPDIR_SEED/calif-cli.XXXXXX.json")"
  printf '{"puntaje":%s,"comentario":"%s"}' "$puntaje" "$(json_escape "$comentario")" >"$tmp"
  http_request POST "/calificacion/cliente/${cliente_id}" "200" "$token_local" "$tmp" >/dev/null
}

crear_reclamo_api() {
  local token_cli="$1" pedido_id="$2" motivo="$3" tmp
  tmp="$(mktemp "$TMPDIR_SEED/reclamo.XXXXXX.json")"
  printf '{"idPedido":%s,"motivo":"%s"}' "$pedido_id" "$(json_escape "$motivo")" >"$tmp"
  http_request POST "/clientes/yo/reclamos" "200" "$token_cli" "$tmp" >/dev/null
}

json_plato_ids_disponibles() {
  echo "$1" | grep -oE '"id":[0-9]+,"localId"' | sed 's/"id":\([0-9]*\),.*/\1/'
}

pedidos_en_espera_local_api() {
  local token="$1" body
  body="$(http_request GET "/locales/yo/pedidos" "200" "$token" "" "application/json" \
    "estadoPedido=EN_ESPERA&size=100&page=0")"
  echo "$body" | grep -oE '"id":[0-9]+,"[Cc]lienteId"' | sed 's/"id":\([0-9]*\),.*/\1/'
}

platos_disponibles_ids() {
  local local_token="$1"
  local offset="${2:-0}"
  local body id
  body="$(http_request GET "/locales/yo/platos" "200" "$local_token" "" "application/json" \
    "estaDisponible=true")"
  # Cada plato empieza con "id":N,"localId" — distingue de ids anidados (categorias, promociones)
  id="$(echo "$body" | grep -oE '"id":[0-9]+,"localId"' | sed -n "$((offset + 1))p" | grep -oE '[0-9]+' | head -1)"
  [[ -n "$id" ]] || die "No hay plato disponible en offset ${offset}"
  echo "$id"
}

rechazar_pedido() {
  local token_local="$1"
  local pedido_id="$2"
  http_request POST "/locales/yo/pedidos/${pedido_id}/reject" "200" "$token_local" >/dev/null
}

cancelar_pedido() {
  local token_cliente="$1"
  local pedido_id="$2"
  http_request PATCH "/clientes/yo/pedidos/${pedido_id}/cancelar" "200" "$token_cliente" >/dev/null
}

agregar_favorito() {
  local token="$1" plato_id="$2"
  http_request POST "/clientes/favoritos" "200" "$token" "" "application/json" "platoId=${plato_id}" >/dev/null
}

seed_platos() {
  local local_token="$1"
  local slug="$2"
  local -n menu
  case "$slug" in
    l-aprobado-hab-disp) menu=SEED_PLATOS_MENU_A ;;
    l-aprobado-hab-nodisp) menu=SEED_PLATOS_MENU_B ;;
    l-aprobado-bloq-nodisp) menu=SEED_PLATOS_MENU_D ;;
    l-aprobado-hab-disp-2) menu=SEED_PLATOS_MENU_E ;;
    l-aprobado-hab-disp-3) menu=SEED_PLATOS_MENU_F ;;
    *) die "Menú seed no definido para local: $slug" ;;
  esac
  local entry nombre descripcion precio categoria creados=0
  for entry in "${menu[@]}"; do
    IFS='|' read -r nombre descripcion precio categoria _disponible <<<"$entry"
    crear_plato "$local_token" "$nombre" "$descripcion" "$precio" "true" "$categoria"
    creados=$((creados + 1))
  done
  SEED_PLATOS_COUNT=$creados
}

seed_platos_minimos() {
  local local_token="$1"
  local entry nombre descripcion precio categoria disponible
  for entry in "${SEED_PLATOS_MENU_MINI[@]}"; do
    IFS='|' read -r nombre descripcion precio categoria disponible <<<"$entry"
    crear_plato "$local_token" "$nombre" "$descripcion" "$precio" "$disponible" "$categoria"
  done
}

seed_cliente() {
  local slug="$1"
  local email nombre apellido ci calle numero verif_txt estado_txt
  local verificado_final bloqueado_final
  email="$(build_email "$slug")"
  ci="$(ci_from_slug "$slug")"
  verificado_final="$(seed_cliente_field "$slug" verificado)"
  bloqueado_final="$(seed_cliente_field "$slug" bloqueado)"

  IFS='|' read -r nombre apellido <<<"$(nombre_apellido_cliente_por_slug "$slug")"
  IFS='|' read -r calle numero <<<"$(direccion_cliente_por_slug "$slug")"

  registrar_cliente "$email" "$nombre" "$apellido" "$ci" "$calle" "$numero" "Centro"
  marcar_direccion_usada "$(direccion_key "$calle" "$numero")"

  verif_txt="NO"
  [[ "$verificado_final" == "true" ]] && verif_txt="SI"
  estado_txt="HABILITADO"
  [[ "$bloqueado_final" == "true" ]] && estado_txt="BLOQUEADO"

  append_result "$email" "CLIENTE" "$estado_txt" "$verif_txt" "N/A" "N/A" "N/A" "0" "0"
}

direccion_ya_usada() {
  local key="$1" used
  key="$(normalizar_direccion_key "$key")"
  for used in "${SEED_DIRECCIONES_USADAS[@]}"; do
    [[ "$(normalizar_direccion_key "$used")" == "$key" ]] && return 0
  done
  return 1
}

marcar_direccion_usada() {
  SEED_DIRECCIONES_USADAS+=("$(normalizar_direccion_key "$1")")
}

normalizar_calle_seed() {
  local c="$1"
  c="${c#Calle }"
  c="${c#Avenida }"
  c="${c#Boulevard }"
  c="${c#Bulevar }"
  echo "$c" | tr '[:upper:]' '[:lower:]'
}

direccion_key() {
  echo "$(normalizar_calle_seed "$1")|$2"
}

normalizar_direccion_key() {
  local key="$1" calle numero
  calle="${key%|*}"
  numero="${key##*|}"
  direccion_key "$calle" "$numero"
}

verificar_direcciones_seed_definicion() {
  local -a keys=() key slug calle numero localidad entry

  for slug in c-habilitado c-noverificado c-bloqueado c-bloqueado-noverificado; do
    IFS='|' read -r calle numero <<<"$(direccion_cliente_por_slug "$slug")"
    keys+=("$(direccion_key "$calle" "$numero")")
  done

  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    IFS='|' read -r calle numero <<<"$(direccion_local_por_slug "$slug")"
    keys+=("$(direccion_key "$calle" "$numero")")
  done < <(seed_locales_catalog)

  for entry in "${SEED_DIRECCIONES_MVD[@]}"; do
    IFS='|' read -r localidad calle numero <<<"$entry"
    keys+=("$(direccion_key "$calle" "$numero")")
  done

  local -A seen=()
  for key in "${keys[@]}"; do
    [[ -n "${seen[$key]:-}" ]] \
      && die "Dirección seed duplicada (calle|numero normalizado): ${key}"
    seen[$key]=1
  done

  local reservadas=0
  if [[ -n "$QUICK_MODE" ]]; then
    local -a fijas_quick=()
    while IFS= read -r slug; do
      [[ -z "$slug" ]] && continue
      if [[ "$slug" == "c-habilitado" ]]; then
        IFS='|' read -r calle numero <<<"$(direccion_cliente_por_slug "$slug")"
        fijas_quick+=("$(direccion_key "$calle" "$numero")")
      fi
    done < <(seed_clientes_catalog)
    while IFS= read -r slug; do
      [[ -z "$slug" ]] && continue
      IFS='|' read -r calle numero <<<"$(direccion_local_por_slug "$slug")"
      fijas_quick+=("$(direccion_key "$calle" "$numero")")
    done < <(seed_locales_catalog)
    for key in "${fijas_quick[@]}"; do
      [[ -n "${seen[$key]:-}" ]] \
        || die "Dirección quick no reservada en catálogo: ${key}"
    done
  else
    for key in "${SEED_DIRECCIONES_USADAS[@]}"; do
      key="$(normalizar_direccion_key "$key")"
      reservadas=$((reservadas + 1))
      [[ -n "${seen[$key]:-}" ]] \
        || die "SEED_DIRECCIONES_USADAS desincronizada: ${key} no está en clientes/locales fijos"
    done
    [[ "$reservadas" -eq 13 ]] \
      || die "SEED_DIRECCIONES_USADAS debe tener 13 entradas (tiene ${reservadas})"
  fi

  if [[ -z "$QUICK_MODE" ]]; then
    local fijas extras necesarias disponibles
    fijas=13
    extras=$SEED_CLIENTES_HABILITADOS_EXTRA
    necesarias=$((fijas + extras))
    disponibles=${#keys[@]}
    [[ "$disponibles" -ge "$necesarias" ]] \
      || die "Pool insuficiente: ${disponibles} direcciones únicas, se necesitan ${necesarias}"
  fi
}

seed_email_sql_like_clientes() {
  echo "'c-%@${SEED_EMAIL_DOMAIN}'"
}

seed_email_sql_like_locales() {
  echo "'l-%@${SEED_EMAIL_DOMAIN}'"
}

verificar_coordenadas_unicas_seed() {
  local like_cli like_loc dups
  like_cli="$(seed_email_sql_like_clientes)"
  like_loc="$(seed_email_sql_like_locales)"
  dups="$(psql_query "
    SELECT lat || ',' || lon || ' x' || COUNT(*) || ': ' ||
           string_agg(email, ', ' ORDER BY email)
    FROM (
      SELECT u.email, c.lat, c.lon
      FROM clientes c JOIN usuarios u ON u.id = c.id
      WHERE u.email LIKE ${like_cli} AND c.lat IS NOT NULL
      UNION ALL
      SELECT u.email, l.lat, l.lon
      FROM locales l JOIN usuarios u ON u.id = l.id
      WHERE u.email LIKE ${like_loc} AND l.lat IS NOT NULL
    ) t
    GROUP BY lat, lon
    HAVING COUNT(*) > 1
    ORDER BY 1
    LIMIT 5;")"
  [[ -z "$dups" ]] \
    || die "Coordenadas geocodificadas duplicadas entre clientes/locales seed:
$(echo "$dups" | sed 's/^/       /')"
}

fecha_nacimiento_cliente_seed() {
  local idx="$1"
  local dia mes anio
  dia=$(( (idx % 28) + 1 ))
  mes=$(( (idx % 12) + 1 ))
  anio=$(( 1975 + (idx % 25) ))
  printf '%02d/%02d/%04d' "$dia" "$mes" "$anio"
}

registro_fallo_es_direccion() {
  local detail title
  detail="$(json_field "$HTTP_LAST_BODY" "detail")"
  title="$(json_field "$HTTP_LAST_BODY" "title")"
  case "${detail}${title}" in
    *dirección*|*direccion*|*TomTom*|*tomtom*) return 0 ;;
    *) return 1 ;;
  esac
}

seed_clientes_habilitados_extra_init() {
  local -A used_pairs=()
  local -a _n _a
  local i j attempt count key nombre apellido
  count=${#SEED_NOMBRES_CLIENTES[@]}

  used_pairs["Lucas|Fernandez"]=1
  used_pairs["Valentina|Rodriguez"]=1
  used_pairs["Martin|Gonzalez"]=1
  used_pairs["Sofia|Pereira"]=1

  mapfile -t _n < <(printf '%s\n' "${SEED_NOMBRES_CLIENTES[@]}" | shuf)
  mapfile -t _a < <(printf '%s\n' "${SEED_APELLIDOS_CLIENTES[@]}" | shuf)
  mapfile -t SEED_DIRS_SHUF < <(printf '%s\n' "${SEED_DIRECCIONES_MVD[@]}" | shuf)
  SEED_DIRS_SHUF_IDX=0
  SEED_PARES_NOMBRE_APELLIDO=()

  for ((i = 0; i < SEED_CLIENTES_HABILITADOS_EXTRA; i++)); do
    nombre="${_n[$((i % count))]}"
    j=$(( (i * 17 + 3) % count ))
    key=""
    for ((attempt = 0; attempt < count; attempt++)); do
      apellido="${_a[$(( (j + attempt) % count ))]}"
      key="${nombre}|${apellido}"
      [[ -z "${used_pairs[$key]:-}" ]] && break
      key=""
    done
    [[ -n "$key" ]] || die "No se pudo asignar par nombre/apellido único para c-habilitado-$((i + 2))"
    used_pairs[$key]=1
    SEED_PARES_NOMBRE_APELLIDO+=("$key")
  done
}

seed_clientes_habilitados_extra_one() {
  local i="$1"
  local idx slug email nombre apellido ci localidad calle numero addr_key
  local ok intentos saltos max_intentos max_saltos ultimo_error

  idx=$((i - 2))
  slug="c-habilitado-${i}"
  email="$(build_email "$slug")"
  ci="$(ci_from_slug "$slug")"
  IFS='|' read -r nombre apellido <<<"${SEED_PARES_NOMBRE_APELLIDO[$idx]}"
  ok=0
  intentos=0
  saltos=0
  max_intentos=${#SEED_DIRECCIONES_MVD[@]}
  max_saltos=$((max_intentos * 3))
  ultimo_error=""

  while [[ "$ok" -eq 0 && "$intentos" -lt "$max_intentos" && "$saltos" -lt "$max_saltos" ]]; do
    if [[ "$SEED_DIRS_SHUF_IDX" -ge ${#SEED_DIRS_SHUF[@]} ]]; then
      mapfile -t SEED_DIRS_SHUF < <(printf '%s\n' "${SEED_DIRECCIONES_MVD[@]}" | shuf)
      SEED_DIRS_SHUF_IDX=0
    fi
    IFS='|' read -r localidad calle numero <<<"${SEED_DIRS_SHUF[$SEED_DIRS_SHUF_IDX]}"
    SEED_DIRS_SHUF_IDX=$((SEED_DIRS_SHUF_IDX + 1))
    addr_key="$(direccion_key "$calle" "$numero")"
    if direccion_ya_usada "$addr_key"; then
      saltos=$((saltos + 1))
      continue
    fi
    intentos=$((intentos + 1))
    if try_registrar_cliente "$email" "$nombre" "$apellido" "$ci" "$calle" "$numero" \
        "$localidad" "$(fecha_nacimiento_cliente_seed "$idx")"; then
      marcar_direccion_usada "$addr_key"
      ok=1
    else
      ultimo_error="$(problem_detail "$HTTP_LAST_BODY")"
      if ! registro_fallo_es_direccion; then
        die "POST /registrar-cliente ${email} → ${ultimo_error}"
      fi
    fi
  done

  if [[ "$ok" -ne 1 ]]; then
    if [[ "$saltos" -ge "$max_saltos" ]]; then
      die "Sin direcciones disponibles para ${email} (pool agotado)"
    fi
    if registro_fallo_es_direccion && tomtom_sin_creditos; then
      die "No se pudo registrar ${email} tras ${intentos} intentos de dirección: ${ultimo_error}

$(texto_tomtom_sin_creditos)"
    fi
    die "No se pudo registrar ${email} tras ${intentos} intentos de dirección: ${ultimo_error}"
  fi

  append_result "$email" "CLIENTE" "HABILITADO" "NO" "N/A" "N/A" "N/A" "0" "0"
}

cache_local_session() {
  local slug="$1" email
  email="$(build_email "$slug")"
  login "/login-local" "$email"
  SEED_LOCAL_TOKEN_CACHE[$slug]="$LOGIN_LAST_TOKEN"
  SEED_LOCAL_ID_CACHE[$slug]="$(json_num_field "$HTTP_LAST_BODY" "id")"
}

cache_cliente_session() {
  local slug="$1" email
  email="$(build_email "$slug")"
  login "/login" "$email"
  SEED_CLIENTE_TOKEN_CACHE[$slug]="$LOGIN_LAST_TOKEN"
  SEED_CLIENTE_ID_CACHE[$slug]="$(json_num_field "$HTTP_LAST_BODY" "id")"
}

preparar_local_para_pedidos() {
  local slug="$1" email="$2" local_token
  if [[ "$(seed_local_field "$slug" bloqueado)" == "true" ]]; then
    desbloquear_usuario "LOCAL" "$email"
  fi
  login "/login-local" "$email"
  local_token="$LOGIN_LAST_TOKEN"
  asegurar_platos_disponibles_para_pedidos "$email"
  http_request PUT "/locales/yo/disponibilidad/activar" "200" "$local_token" >/dev/null
}

pedidos_par_ids() {
  local key="$1"
  echo "${SEED_PEDIDOS_POR_PAR[$key]:-}"
}

pedidos_par_count() {
  local key="$1" ids
  ids="$(pedidos_par_ids "$key")"
  [[ -z "$ids" ]] && echo 0 && return
  echo "$ids" | wc -w | tr -d ' '
}

pedidos_par_add() {
  local key="$1" id="$2"
  if [[ -z "${SEED_PEDIDOS_POR_PAR[$key]:-}" ]]; then
    SEED_PEDIDOS_POR_PAR[$key]="$id"
  else
    SEED_PEDIDOS_POR_PAR[$key]+=" $id"
  fi
}

pedidos_par_first_en_espera() {
  local key="$1" id estado
  for id in $(pedidos_par_ids "$key"); do
    estado="$(pedido_estado_sql "$id")"
    [[ "$estado" == "EN_ESPERA" ]] && echo "$id" && return 0
  done
  return 1
}

pedidos_par_first_entregable() {
  local key="$1" id estado
  for id in $(pedidos_par_ids "$key"); do
    estado="$(pedido_estado_sql "$id")"
    case "$estado" in
      EN_ESPERA|ENVIADO) echo "$id" && return 0 ;;
    esac
  done
  for id in $(pedidos_par_ids "$key"); do
    estado="$(pedido_estado_sql "$id")"
    [[ "$estado" == "ENTREGADO" ]] && echo "$id" && return 0
  done
  return 1
}

entregar_pedido_par() {
  local slug_cli="$1" slug_loc="$2" pedido_id="$3"
  local token_cli token_local
  token_cli="${SEED_CLIENTE_TOKEN_CACHE[$slug_cli]:-}"
  token_local="${SEED_LOCAL_TOKEN_CACHE[$slug_loc]:-}"
  [[ -n "$token_cli" && -n "$token_local" ]] || die "Sesión faltante para entregar ${slug_cli}@${slug_loc}"
  case "$(pedido_estado_sql "$pedido_id")" in
    EN_ESPERA)
      accept_pedido "$token_local" "$pedido_id" 30
      confirmar_entrega_pedido "$token_cli" "$pedido_id"
      ;;
    ENVIADO) confirmar_entrega_pedido "$token_cli" "$pedido_id" ;;
    ENTREGADO) ;;
    *) die "Pedido ${pedido_id} no entregable desde $(pedido_estado_sql "$pedido_id")" ;;
  esac
}

seed_pedidos_crear() {
  local -a locales clientes
  local slug_cli slug_loc email_cli email_local token_cli local_id token_local
  local n i plato_id metodo key
  local -a metodos=(EFECTIVO DEBITO CREDITO)
  declare -gA SEED_PEDIDOS_POR_PAR SEED_LOCAL_ID_CACHE SEED_LOCAL_TOKEN_CACHE
  declare -gA SEED_CLIENTE_ID_CACHE SEED_CLIENTE_TOKEN_CACHE
  SEED_PEDIDOS_POR_PAR=()
  SEED_LOCAL_ID_CACHE=()
  SEED_LOCAL_TOKEN_CACHE=()
  SEED_CLIENTE_ID_CACHE=()
  SEED_CLIENTE_TOKEN_CACHE=()

  mapfile -t locales < <(locales_pedidos_seed)
  mapfile -t clientes < <(clientes_con_pedidos_seed)

  for slug_local in "${locales[@]}"; do
    [[ -z "$slug_local" ]] && continue
    email_local="$(build_email "$slug_local")"
    preparar_local_para_pedidos "$slug_local" "$email_local"
    cache_local_session "$slug_local"
  done

  SEED_PEDIDOS_COUNT=0
  for slug_cli in $(seed_clientes_catalog); do
    [[ -z "$slug_cli" ]] && continue
    [[ "$(seed_cliente_field "$slug_cli" verificado)" == "true" ]] || continue
    [[ "$(seed_cliente_field "$slug_cli" vinculos)" == "true" ]] || continue
    cache_cliente_session "$slug_cli"
    token_cli="${SEED_CLIENTE_TOKEN_CACHE[$slug_cli]}"

    for slug_local in "${locales[@]}"; do
      [[ -z "$slug_local" ]] && continue
      n="$(cantidad_pedidos_par "$slug_cli" "$slug_local")"
      [[ "$n" -eq 0 ]] && continue
      key="$(par_key "$slug_cli" "$slug_local")"
      local_id="${SEED_LOCAL_ID_CACHE[$slug_local]}"
      token_local="${SEED_LOCAL_TOKEN_CACHE[$slug_local]}"

      for ((i = 0; i < n; i++)); do
        plato_id="$(platos_disponibles_ids "$token_local" $((i % 10)))"
        metodo="${metodos[$((i % ${#metodos[@]}))]}"
        pedidos_par_add "$key" "$(crear_pedido_api "$token_cli" "$local_id" "$plato_id" "$metodo" 0)"
        SEED_PEDIDOS_COUNT=$(( SEED_PEDIDOS_COUNT + 1 ))
      done
    done
  done
}

seed_pedidos_cancelar() {
  local slug_cli slug_loc key pedido_id token_cli total
  for slug_cli in $(seed_clientes_catalog); do
    [[ -z "$slug_cli" ]] && continue
    [[ "$(seed_cliente_field "$slug_cli" verificado)" == "true" ]] || continue
    [[ "$(seed_cliente_field "$slug_cli" vinculos)" == "true" ]] || continue
    token_cli="${SEED_CLIENTE_TOKEN_CACHE[$slug_cli]}"
    for slug_local in $(locales_pedidos_seed); do
      [[ -z "$slug_local" ]] && continue
      key="$(par_key "$slug_cli" "$slug_local")"
      total="$(pedidos_par_count "$key")"
      (( total > 2 )) || continue
      pedido_id="$(pedidos_par_first_en_espera "$key")" || continue
      cancelar_pedido "$token_cli" "$pedido_id"
    done
  done
}

seed_pedidos_accept() {
  local slug_local email_local token_local pedido_id total aceptar
  local -a ids
  for slug_local in $(locales_pedidos_seed); do
    [[ -z "$slug_local" ]] && continue
    email_local="$(build_email "$slug_local")"
    token_local="${SEED_LOCAL_TOKEN_CACHE[$slug_local]}"
    mapfile -t ids < <(pedidos_en_espera_local_api "$token_local")
    total=${#ids[@]}
    (( total > 2 )) || continue
    aceptar=$(( total - 1 ))
    for ((i = 0; i < aceptar; i++)); do
      pedido_id="${ids[$i]}"
      [[ -n "$pedido_id" ]] || continue
      accept_pedido "$token_local" "$pedido_id" 30
    done
  done
}

seed_pedidos_entregas_y_calificaciones() {
  local slug_cli slug_loc key pedido_id local_id token_cli comentario
  local -a locales_cliente
  local hizo_positiva=0 hizo_media=0 puntaje

  for slug_cli in $(seed_clientes_catalog); do
    [[ -z "$slug_cli" ]] && continue
    [[ "$(seed_cliente_field "$slug_cli" verificado)" == "true" ]] || continue
    [[ "$(seed_cliente_field "$slug_cli" vinculos)" == "true" ]] || continue
    token_cli="${SEED_CLIENTE_TOKEN_CACHE[$slug_cli]}"
    mapfile -t locales_cliente < <(locales_pedidos_seed)
    hizo_positiva=0
    hizo_media=0

    for slug_loc in "${locales_cliente[@]}"; do
      [[ -z "$slug_loc" ]] && continue
      key="$(par_key "$slug_cli" "$slug_loc")"
      (( $(pedidos_par_count "$key") > 0 )) || continue
      pedido_id="$(pedidos_par_first_entregable "$key")" || continue
      entregar_pedido_par "$slug_cli" "$slug_loc" "$pedido_id"
      local_id="${SEED_LOCAL_ID_CACHE[$slug_loc]}"
      if [[ "$hizo_positiva" -eq 0 ]]; then
        puntaje=5
        hizo_positiva=1
      elif [[ "$hizo_media" -eq 0 ]]; then
        puntaje=3
        hizo_media=1
      else
        continue
      fi
      comentario="$(comentario_calificacion_seed "$(build_email "$slug_cli")" "$(build_email "$slug_loc")" "cliente")"
      calificar_local_api "$token_cli" "$local_id" "$puntaje" "$comentario"
      SEED_PAR_CALIFICADO[$key]=1
      SEED_CALIFICACIONES_COUNT=$(( SEED_CALIFICACIONES_COUNT + 1 ))
    done
  done
}

seed_pedidos_reclamos_negativos() {
  local slug_cli slug_loc key pedido_id token_cli local_id total motivo_idx=0 puntaje comentario motivo
  for slug_cli in $(seed_clientes_catalog); do
    [[ -z "$slug_cli" ]] && continue
    [[ "$(seed_cliente_field "$slug_cli" verificado)" == "true" ]] || continue
    [[ "$(seed_cliente_field "$slug_cli" vinculos)" == "true" ]] || continue
    token_cli="${SEED_CLIENTE_TOKEN_CACHE[$slug_cli]}"
    for slug_loc in $(locales_pedidos_seed); do
      [[ -z "$slug_loc" ]] && continue
      key="$(par_key "$slug_cli" "$slug_loc")"
      total="$(pedidos_par_count "$key")"
      (( total > 2 )) || continue
      [[ -n "${SEED_PAR_CALIFICADO[$key]:-}" ]] && continue
      pedido_id="$(pedidos_par_first_entregable "$key")" || continue
      entregar_pedido_par "$slug_cli" "$slug_loc" "$pedido_id"
      pedido_id="$(pedidos_par_first_entregable "$key")" || pedido_id="$(pedidos_par_ids "$key" | awk '{print $NF}')"
      [[ -n "$pedido_id" ]] || continue
      motivo="${SEED_MOTIVOS_RECLAMO[$((motivo_idx % ${#SEED_MOTIVOS_RECLAMO[@]}))]}"
      motivo_idx=$(( motivo_idx + 1 ))
      crear_reclamo_api "$token_cli" "$pedido_id" "$motivo"
      SEED_RECLAMOS_COUNT=$(( SEED_RECLAMOS_COUNT + 1 ))
      local_id="${SEED_LOCAL_ID_CACHE[$slug_loc]}"
      puntaje=$(( 1 + $(hash_num "${slug_cli}:${slug_loc}:neg") % 2 ))
      comentario="$(comentario_calificacion_seed "$(build_email "$slug_cli")" "$(build_email "$slug_loc")" "cliente")"
      calificar_local_api "$token_cli" "$local_id" "$puntaje" "$comentario"
      SEED_PAR_CALIFICADO[$key]=1
      SEED_CALIFICACIONES_COUNT=$(( SEED_CALIFICACIONES_COUNT + 1 ))
    done
  done
}

seed_favoritos_desde_pedidos() {
  local slug email token_cli plato_id
  SEED_FAVORITOS_COUNT=0
  for slug in $(seed_clientes_catalog); do
    [[ -z "$slug" ]] && continue
    [[ "$(seed_cliente_field "$slug" verificado)" == "true" ]] || continue
    email="$(build_email "$slug")"
    login "/login" "$email"
    token_cli="$LOGIN_LAST_TOKEN"
    mapfile -t platos < <(platos_pedidos_cliente_sql "$email")
    [[ ${#platos[@]} -gt 0 ]] || continue
    plato_id="${platos[0]}"
    agregar_favorito "$token_cli" "$plato_id"
    SEED_FAVORITOS_COUNT=$(( SEED_FAVORITOS_COUNT + 1 ))
  done
}

seed_calificaciones_locales_clientes() {
  local slug_cli slug_loc key pedido_id token_local cliente_id comentario puntaje existe
  for slug_loc in $(locales_pedidos_seed); do
    [[ -z "$slug_loc" ]] && continue
    token_local="${SEED_LOCAL_TOKEN_CACHE[$slug_loc]}"
    for slug_cli in $(seed_clientes_catalog); do
      [[ -z "$slug_cli" ]] && continue
      [[ "$(seed_cliente_field "$slug_cli" verificado)" == "true" ]] || continue
      key="$(par_key "$slug_cli" "$slug_loc")"
      pedido_id="$(psql_query "SELECT p.id FROM pedidos p
        JOIN usuarios cu ON cu.id = p.cliente_id
        JOIN usuarios lu ON lu.id = p.local_id
        WHERE cu.email = '$(sql_escape "$(build_email "$slug_cli")")'
          AND lu.email = '$(sql_escape "$(build_email "$slug_loc")")'
          AND p.estado_pedido = 'ENTREGADO'
        ORDER BY p.id LIMIT 1;")"
      [[ -n "$pedido_id" ]] || continue
      existe="$(psql_query "SELECT 1 FROM calificaciones c
        JOIN usuarios lu ON lu.id = c.local_id
        WHERE lu.email = '$(sql_escape "$(build_email "$slug_loc")")'
          AND c.cliente_id = ${SEED_CLIENTE_ID_CACHE[$slug_cli]}
          AND c.tipo = 'LOCAL_A_CLIENTE' LIMIT 1;")"
      [[ -n "$existe" ]] && continue
      cliente_id="${SEED_CLIENTE_ID_CACHE[$slug_cli]}"
      puntaje="$(puntaje_calificacion_seed "$(build_email "$slug_cli")" "$(build_email "$slug_loc")" "local")"
      comentario="$(comentario_calificacion_seed "$(build_email "$slug_cli")" "$(build_email "$slug_loc")" "local")"
      calificar_cliente_api "$token_local" "$cliente_id" "$puntaje" "$comentario"
      SEED_CALIFICACIONES_COUNT=$(( SEED_CALIFICACIONES_COUNT + 1 ))
    done
  done
}

seed_pedidos_postventa() {
  declare -gA SEED_PAR_CALIFICADO=()
  SEED_CALIFICACIONES_COUNT=0
  SEED_RECLAMOS_COUNT=0
  SEED_FAVORITOS_COUNT=0
  seed_pedidos_crear
  seed_pedidos_cancelar
  seed_pedidos_accept
  seed_pedidos_entregas_y_calificaciones
  seed_pedidos_reclamos_negativos
  seed_favoritos_desde_pedidos
  seed_calificaciones_locales_clientes
  SEED_PEDIDOS_COUNT="$(contar_total_pedidos)"
}

desactivar_platos_local() {
  local slug="$1" cant="${2:-10}"
  local email token body tmp id count=0
  [[ "$(seed_local_field "$slug" solicitud)" == "aprobado" ]] || return 0
  email="$(build_email "$slug")"
  login "/login-local" "$email"
  token="$LOGIN_LAST_TOKEN"
  body="$(http_request GET "/locales/yo/platos" "200" "$token" "" "application/json" \
    "estaDisponible=true&size=50")"
  tmp="$(mktemp "$TMPDIR_SEED/plato-off.XXXXXX.json")"
  for id in $(json_plato_ids_disponibles "$body"); do
    [[ $count -ge $cant ]] && break
    printf '{"estaDisponible":false}' >"$tmp"
    http_request PUT "/locales/yo/platos/${id}" "200" "$token" "$tmp" "multipart" >/dev/null
    count=$(( count + 1 ))
  done
}

finalizar_estados_seed() {
  local slug email bloqueado disp estado_txt disponible_txt
  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    [[ "$(seed_local_field "$slug" solicitud)" == "aprobado" ]] || continue
    desactivar_platos_local "$slug" 10
  done < <(seed_locales_catalog)

  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    [[ "$(seed_local_field "$slug" solicitud)" == "aprobado" ]] || continue
    disp="$(seed_local_field "$slug" disp)"
    [[ "$disp" == "true" ]] && continue
    email="$(build_email "$slug")"
    login "/login-local" "$email"
    http_request PUT "/locales/yo/disponibilidad/cerrar" "200" "$LOGIN_LAST_TOKEN" >/dev/null
    result_set_fields "$email" "disponible=NO"
  done < <(seed_locales_catalog)

  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    bloqueado="$(seed_local_field "$slug" bloqueado)"
    [[ "$bloqueado" == "true" ]] || continue
    email="$(build_email "$slug")"
    bloquear_usuario "LOCAL" "$email"
    result_set_fields "$email" "estado=BLOQUEADO" "habilitado=BLOQUEADO" "disponible=NO"
  done < <(seed_locales_catalog)

  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    bloqueado="$(seed_cliente_field "$slug" bloqueado)"
    [[ "$bloqueado" == "true" ]] || continue
    email="$(build_email "$slug")"
    bloquear_usuario "CLIENTE" "$email"
    result_set_fields "$email" "estado=BLOQUEADO"
  done < <(seed_clientes_catalog)

  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    [[ "$(seed_local_field "$slug" solicitud)" == "aprobado" ]] || continue
    email="$(build_email "$slug")"
    bloqueado="$(seed_local_field "$slug" bloqueado)"
    disp="$(seed_local_field "$slug" disp)"
    if [[ "$bloqueado" == "true" ]]; then
      estado_txt="BLOQUEADO"
    else
      estado_txt="HABILITADO"
    fi
    if [[ "$disp" == "true" && "$bloqueado" != "true" ]]; then
      disponible_txt="SI"
    else
      disponible_txt="NO"
    fi
    result_set_fields "$email" "estado=${estado_txt}" "habilitado=${estado_txt}" "disponible=${disponible_txt}"
  done < <(seed_locales_catalog)
}

registrar_local_seed() {
  local slug="$1"
  local email rut calle numero
  email="$(build_email "$slug")"
  rut="$(rut_from_slug "$slug")"
  IFS='|' read -r calle numero <<<"$(direccion_local_por_slug "$slug")"
  registrar_local "$email" "$slug" "$rut" "$calle" "$numero"
  marcar_direccion_usada "$(direccion_key "$calle" "$numero")"
  append_result "$email" "LOCAL" "HABILITADO" "N/A" "PENDIENTE" "HABILITADO" "NO" "0" "0"
}

resolver_solicitudes_admin() {
  local slug email solicitud solicitud_id solicitud_txt
  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    solicitud="$(seed_local_field "$slug" solicitud)"
    [[ "$solicitud" == "pendiente" ]] && continue
    email="$(build_email "$slug")"
    solicitud_id="$(resolver_solicitud_api "$email")"
    if [[ "$solicitud" == "rechazado" ]]; then
      http_request PUT "/locales/solicitudes/${solicitud_id}/rechazar" "200" "$ADMIN_TOKEN" >/dev/null
    else
      http_request PUT "/locales/solicitudes/${solicitud_id}/aprobar" "200" "$ADMIN_TOKEN" >/dev/null
    fi
    solicitud_txt="$(uppercase "$solicitud")"
    result_set_fields "$email" "solicitud=${solicitud_txt}"
  done < <(seed_locales_catalog)
}

seed_platos_locales_aprobados() {
  local slug email local_token platos
  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    [[ "$(seed_local_field "$slug" solicitud)" == "aprobado" ]] || continue
    email="$(build_email "$slug")"
    login "/login-local" "$email"
    local_token="$LOGIN_LAST_TOKEN"
    seed_platos "$local_token" "$slug"
    platos=$SEED_PLATOS_COUNT
    result_set_fields "$email" "platos=${platos}"
  done < <(seed_locales_catalog)
}

seed_promociones_locales_habilitados() {
  local slug email bloqueado disp local_token promociones
  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    [[ "$(seed_local_field "$slug" solicitud)" == "aprobado" ]] || continue
    bloqueado="$(seed_local_field "$slug" bloqueado)"
    disp="$(seed_local_field "$slug" disp)"
    [[ "$bloqueado" != "true" && "$disp" == "true" ]] || continue
    email="$(build_email "$slug")"
    login "/login-local" "$email"
    local_token="$LOGIN_LAST_TOKEN"
    seed_promociones_local "$local_token"
    promociones=$SEED_PROMOCIONES_COUNT
    result_set_fields "$email" "promociones=${promociones}"
  done < <(seed_locales_catalog)
}

verificar_clientes_seed() {
  local slug email
  while IFS= read -r slug; do
    [[ -z "$slug" ]] && continue
    [[ "$(seed_cliente_field "$slug" verificado)" == "true" ]] || continue
    email="$(build_email "$slug")"
    verificar_cliente_api "$email"
    result_set_fields "$email" "verificado=SI"
  done < <(seed_clientes_catalog)
}

asegurar_platos_disponibles_para_pedidos() {
  local email="$1" disponibles
  disponibles="$(contar_platos_disponibles_local "$email")"
  [[ "${disponibles:-0}" -ge "$SEED_PLATOS_DISP_MIN" ]] \
    || die "Local ${email} tiene ${disponibles} platos disponibles; se necesitan ${SEED_PLATOS_DISP_MIN}"
}

contar_pedidos_usuario() {
  local email="$1" rol="$2" esc col
  esc="$(sql_escape "$email")"
  if [[ "$rol" == "CLIENTE" ]]; then
    col="cliente_id"
  else
    col="local_id"
  fi
  psql_query "SELECT COUNT(*) FROM pedidos WHERE ${col} = (
    SELECT id FROM usuarios WHERE email = '${esc}'
  );"
}

contar_total_pedidos() {
  psql_query "SELECT COUNT(*) FROM pedidos;"
}

contar_favoritos_cliente() {
  local email="$1" esc
  esc="$(sql_escape "$email")"
  psql_query "SELECT COUNT(*) FROM favoritos WHERE cliente_id = (
    SELECT id FROM usuarios WHERE email = '${esc}'
  );"
}

contar_calificaciones_usuario() {
  local email="$1" rol="$2" esc col tipo
  esc="$(sql_escape "$email")"
  case "$rol" in
    CLIENTE) col="cliente_id"; tipo="CLIENTE_A_LOCAL" ;;
    LOCAL)   col="local_id";   tipo="LOCAL_A_CLIENTE" ;;
    *) echo 0; return ;;
  esac
  psql_query "SELECT COUNT(*) FROM calificaciones WHERE ${col} = (
    SELECT id FROM usuarios WHERE email = '${esc}'
  ) AND tipo = '${tipo}';"
}

contar_reclamos_usuario() {
  local email="$1" rol="$2" esc
  esc="$(sql_escape "$email")"
  case "$rol" in
    CLIENTE)
      psql_query "SELECT COUNT(*) FROM reclamos WHERE cliente_id = (
        SELECT id FROM usuarios WHERE email = '${esc}'
      );"
      ;;
    LOCAL)
      psql_query "SELECT COUNT(*) FROM reclamos r
        JOIN pedidos p ON p.id = r.pedido_id
        WHERE p.local_id = (
          SELECT id FROM usuarios WHERE email = '${esc}'
        );"
      ;;
    *) echo 0 ;;
  esac
}

contar_platos_local() {
  local email="$1" esc
  esc="$(sql_escape "$email")"
  psql_query "SELECT COUNT(*) FROM platos WHERE local_id = (
    SELECT id FROM usuarios WHERE email = '${esc}'
  );"
}

contar_platos_disponibles_local() {
  local email="$1" esc
  esc="$(sql_escape "$email")"
  psql_query "SELECT COUNT(*) FROM platos WHERE local_id = (
    SELECT id FROM usuarios WHERE email = '${esc}'
  ) AND esta_disponible = true;"
}

assert_prerrequisitos() {
  if ! curl -sS --max-time 5 --connect-timeout 3 \
      "${BASE_URL}/openapi.json" -o /dev/null 2>/dev/null; then
    die "El esquema de la base de datos aún no existe. Levantá la API primero para que inicialice las tablas:
       ./mvnw spring-boot:run
       (o docker compose up si usás la pila completa)"
  fi

  local esquema_listo
  esquema_listo="$(docker exec -i "$DB_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -t -A \
    -c "SELECT 1 FROM information_schema.tables WHERE table_schema='public' AND table_name='usuarios';" \
    2>/dev/null || true)"
  if [[ "$esquema_listo" != "1" ]]; then
    die "El esquema de la base de datos aún no existe. Levantá la API primero para que inicialice las tablas:
       ./mvnw spring-boot:run
       (o docker compose up si usás la pila completa)"
  fi

  local existentes count
  existentes="$(psql_query "SELECT email FROM usuarios WHERE email LIKE 'c-%@${SEED_EMAIL_DOMAIN}' OR email LIKE 'l-%@${SEED_EMAIL_DOMAIN}';")"
  if [[ -n "$existentes" ]]; then
    count="$(echo "$existentes" | grep -c . || true)"
    die "Ya existen usuarios seed (${count}): $(echo "$existentes" | head -3 | tr '\n' ', ' | sed 's/, $//'). Abortando."
  fi
  http_request GET "/openapi.json" "200" >/dev/null
  assert_creditos_tomtom
}

print_resumen() {
  local pedidos favoritos calificaciones reclamos sep
  # Anchos por contenido; cabecera siempre %- (izq.); números en filas con %* (der.)
  local -r W_EMAIL=40 W_ROL=7 W_EST=10 W_VER=10 W_SOL=10 W_HAB=10 W_DISP=5
  local -r W_PED=7 W_PLA=6 W_PRO=6 W_FAV=5 W_CAL=6 W_REC=8
  local -r _FMT_HDR='| %-*s | %-*s | %-*s | %-*s | %-*s | %-*s | %-*s | %-*s | %-*s | %-*s | %-*s | %-*s | %-*s |'
  local -r _FMT_ROW='  | %-*s | %-*s | %-*s | %-*s | %-*s | %-*s | %-*s | %*s | %*s | %*s | %*s | %*s | %*s |'
  sep="$(printf '%.0s─' {1..171})"
  SEED_PEDIDOS_COUNT="$(contar_total_pedidos)"
  printf '\n  \033[1mReporte\033[0m\n'
  printf '  \033[90m%s\033[0m\n' "$sep"
  printf '  \033[90m'"${_FMT_HDR}"'\033[0m\n' \
    "$W_EMAIL" "Email" "$W_ROL" "Rol" "$W_EST" "Estado" "$W_VER" "Verificado" "$W_SOL" "Solicitud" \
    "$W_HAB" "Habilitado" "$W_DISP" "Disp." \
    "$W_PED" "Pedidos" "$W_PLA" "Platos" "$W_PRO" "Promo." \
    "$W_FAV" "Fav." "$W_CAL" "Calif." "$W_REC" "Reclamos"
  printf '  \033[90m%s\033[0m\n' "$sep"
  while IFS=$'\t' read -r email rol estado verificado solicitud habilitado disponible platos promociones; do
    pedidos="$(contar_pedidos_usuario "$email" "$rol")"
    calificaciones="$(contar_calificaciones_usuario "$email" "$rol")"
    reclamos="$(contar_reclamos_usuario "$email" "$rol")"
    if [[ "$rol" == "CLIENTE" ]]; then
      favoritos="$(contar_favoritos_cliente "$email")"
    else
      favoritos="-"
    fi
    printf "${_FMT_ROW}\n" \
      "$W_EMAIL" "$email" "$W_ROL" "$rol" "$W_EST" "$estado" "$W_VER" "$verificado" "$W_SOL" "$solicitud" \
      "$W_HAB" "$habilitado" "$W_DISP" "$disponible" \
      "$W_PED" "$pedidos" "$W_PLA" "$platos" "$W_PRO" "$promociones" \
      "$W_FAV" "$favoritos" "$W_CAL" "$calificaciones" "$W_REC" "$reclamos"
  done <"$RESULT_FILE"
  printf '  \033[90m%s\033[0m\n' "$sep"
  printf '\n  \033[90mTodas las contraseñas de las cuentas seed son %s\033[0m\n' "$PASSWORD"
  if [[ -n "${SEED_START_TS:-}" ]]; then
    printf '  \033[90mTiempo de demora: %s minutos\033[0m\n\n' "$(( (SECONDS - SEED_START_TS) / 60 ))"
  else
    printf '\n'
  fi
}

ADMIN_TOKEN=""
SEED_CALIFICACIONES_COUNT=0
SEED_RECLAMOS_COUNT=0

main() {
  parse_args "$@"
  load_config
  require_commands
  require_docker_running

  _PASO_TOTAL=10

  TMPDIR_SEED="$(mktemp -d)"
  RESULT_FILE="$(mktemp "$TMPDIR_SEED/results.XXXXXX")"
  SEED_START_TS=$SECONDS

  load_plato_images
  verificar_direcciones_seed_definicion
  assert_prerrequisitos

  printf '\n  \033[1mSabore · Seed de datos\033[0m\n'
  printf '  API   %s\n' "$BASE_URL"
  [[ -n "$QUICK_MODE" ]] && printf '  Modo  rápido\n'

  ui_seccion "Admin"
  spinner_start "$ADMIN_EMAIL"
  ensure_admin_session
  paso_ok "$ADMIN_EMAIL"

  ui_seccion "Locales"
  local _slug _total_locales=0
  spinner_start "Registrando locales..."
  while IFS= read -r _slug; do
    [[ -z "$_slug" ]] && continue
    registrar_local_seed "$_slug"
    _total_locales=$(( _total_locales + 1 ))
  done < <(seed_locales_catalog)
  paso_ok "${_total_locales} locales registrados"

  ui_seccion "Solicitudes"
  spinner_start "Resolviendo solicitudes..."
  resolver_solicitudes_admin
  paso_ok "Solicitudes resueltas"

  ui_seccion "Platos"
  spinner_start "Creando platos..."
  seed_platos_locales_aprobados
  paso_ok "Platos de locales aprobados"

  ui_seccion "Promociones"
  spinner_start "Creando promociones..."
  seed_promociones_locales_habilitados
  paso_ok "Promociones creadas"

  ui_seccion "Clientes"
  local _total_clientes=0 _i
  spinner_start "Registrando clientes..."
  while IFS= read -r _slug; do
    [[ -z "$_slug" ]] && continue
    if [[ "$_slug" =~ ^c-habilitado-[0-9]+$ ]]; then
      continue
    fi
    seed_cliente "$_slug"
    _total_clientes=$(( _total_clientes + 1 ))
  done < <(seed_clientes_catalog)
  if [[ -z "$QUICK_MODE" ]]; then
    seed_clientes_habilitados_extra_init
    for _i in $(seq 2 $((SEED_CLIENTES_HABILITADOS_EXTRA + 1))); do
      seed_clientes_habilitados_extra_one "$_i"
      _total_clientes=$(( _total_clientes + 1 ))
    done
  fi
  paso_ok "${_total_clientes} clientes registrados"

  ui_seccion "Verificación"
  spinner_start "Verificando clientes..."
  verificar_clientes_seed
  paso_ok "Clientes verificados"

  verificar_coordenadas_unicas_seed

  ui_seccion "Pedidos y postventa"
  spinner_start "Pedidos, favoritos, reclamos y calificaciones..."
  seed_pedidos_postventa
  paso_ok "${SEED_PEDIDOS_COUNT} pedidos · ${SEED_FAVORITOS_COUNT} favoritos · ${SEED_RECLAMOS_COUNT} reclamos · ${SEED_CALIFICACIONES_COUNT} calificaciones"

  ui_seccion "Cierre"
  spinner_start "Estados finales..."
  finalizar_estados_seed
  paso_ok "Platos, disponibilidad y bloqueos finales"

  print_resumen
}

main "$@"
