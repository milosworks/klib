import { readdirSync, readFileSync, writeFileSync } from 'node:fs'

const url = 'https://maven.milosworks.xyz/releases'
const hidden = /\.(html|md5|sha1|sha256|sha512)$/

const artifacts = readdirSync('releases', { recursive: true, encoding: 'utf8' })
	.filter((file) => file.endsWith('maven-metadata.xml'))
	.sort()
	.map((file) => {
		const xml = readFileSync(`releases/${file}`, 'utf8')
		const read = (tag: string) => xml.match(`<${tag}>(.+?)</${tag}>`)![1]

		return `${read('groupId')}:${read('artifactId')}:${read('latest')}`
	})

function perch(tag: string, title: string, seal: string) {
	return `<div class="perch"><${tag}>${title}</${tag}><i class="${seal}"></i></div>`
}

function code(text: string) {
	const colored = text
		.replace(/"[^"]*"/g, '<em>$&</em>')
		.replace(/^( *)(\w+)/gm, '$1<b>$2</b>')

	return `<pre>${colored}</pre>`
}

function links(names: string[]) {
	return `<pre>${names.map((name) => `<a href="${name}">${name}</a>`).join('\n')}</pre>`
}

function write(folder: string, title: string, body: string) {
	const up = '../'.repeat(folder.split('/').length - 1)

	writeFileSync(
		`${folder}index.html`,
		`<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width">
<title>${title}</title>
<link rel="stylesheet" href="${up}site/style.css">
</head>
<body>
${perch('h1', title.replaceAll('/', '/<wbr>'), 'face')}
${body}
</body>
</html>
`
	)
}

function writeFolder(folder: string) {
	const names = readdirSync(folder, { withFileTypes: true })
		.filter((entry) => !hidden.test(entry.name))
		.map((entry) => (entry.isDirectory() ? `${entry.name}/` : entry.name))
		.sort((a, b) => a.localeCompare(b, 'en', { numeric: true }))

	write(folder, `/${folder}`, links(['../', ...names]))

	names
		.filter((name) => name.endsWith('/'))
		.forEach((name) => writeFolder(folder + name))
}

const kotlin = `repositories {
    maven("${url}")
}

dependencies {
${artifacts.map((artifact) => `    modImplementation("${artifact}")`).join('\n')}
}`

const groovy = `repositories {
    maven { url = "${url}" }
}

dependencies {
${artifacts.map((artifact) => `    modImplementation "${artifact}"`).join('\n')}
}`

write(
	'',
	'MilosWorks Maven',
	`
<h2>Add it to Gradle</h2>
${perch('h3', 'build.gradle.kts', 'resting')}
${code(kotlin)}
${perch('h3', 'build.gradle', 'banana')}
${code(groovy)}

<h2>Browse</h2>
${links(['releases/'])}`
)

writeFolder('releases/')
