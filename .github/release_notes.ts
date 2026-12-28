import { spawnSync } from 'node:child_process'

const sections = {
	feat: 'Features',
	fix: 'Fixes',
	perf: 'Performance',
	refactor: 'Refactoring',
	docs: 'Documentation',
	other: 'Other'
}

function git(...args: string[]) {
	return spawnSync('git', args, { encoding: 'utf8' }).stdout.trim()
}

const tag = process.argv[2]
const repository = `https://github.com/${process.env.GITHUB_REPOSITORY}`
const previous = git('describe', '--tags', '--abbrev=0', `${tag}^`)
const commits = previous
	? git('log', '--no-merges', '--format=%h %s', `${previous}..${tag}`)
	: ''

const entries: Record<string, string[]> = {}

for (const commit of commits.split('\n').filter(Boolean)) {
	const [, sha, subject] = commit.match(/^(\S+) ?(.*)$/)!
	const [, type = '', scope, text] =
		subject.match(/^(\w+)(?:\((.+?)\))?!?:\s*(.+)$/) ?? []

	const known = Object.hasOwn(sections, type.toLowerCase())
	const section = known ? type.toLowerCase() : 'other'
	const line = !known ? subject : scope ? `**${scope}:** ${text}` : text

	entries[section] ??= []
	entries[section].push(`- ${line} ([${sha}](${repository}/commit/${sha}))`)
}

const lists = Object.entries(sections)
	.filter(([section]) => entries[section])
	.map(
		([section, title]) =>
			`### ${title}\n\n${entries[section].join('\n')}`
	)

console.log([process.env.BODY?.trim(), ...lists].filter(Boolean).join('\n\n'))
