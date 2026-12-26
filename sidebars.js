// @ts-check

/** @type {import('@docusaurus/plugin-content-docs').SidebarsConfig} */
module.exports = {
  docs: [
    'intro',
    'getting-started',
    {
      type: 'category',
      label: 'Guides',
      items: [
        'guides/typed-keys',
        'guides/results',
        'guides/diagnostics',
        'guides/lazy-and-buffers',
        'guides/graphs',
        'guides/traversal',
        'guides/shortest-paths',
        'guides/sorting-and-cycles',
        'guides/spanning-trees',
        'guides/grids',
        'guides/grid-paths',
        'guides/matrices',
        'guides/dependencies',
        'guides/versioned-dependencies',
        'guides/incremental-resolution',
        'guides/annotation-processors',
        'guides/processor-pipelines',
        'guides/processor-models',
        'guides/generating-files',
      ],
    },
    'reference',
    'troubleshooting',
    'changelog',
  ],
};
